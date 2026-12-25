package com.selfcarehero.nativeapp.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.selfcarehero.nativeapp.domain.CanonicalBlockState
import com.selfcarehero.nativeapp.domain.CategoryTag
import com.selfcarehero.nativeapp.domain.ConnectedTask
import com.selfcarehero.nativeapp.domain.ConsecutiveBlockSegmentInput
import com.selfcarehero.nativeapp.domain.DateTimeUtils
import com.selfcarehero.nativeapp.domain.FieldbookGuide
import com.selfcarehero.nativeapp.domain.LifeSystem
import com.selfcarehero.nativeapp.domain.MeasurableTarget
import com.selfcarehero.nativeapp.domain.NodeItem
import com.selfcarehero.nativeapp.domain.RelationshipContact
import com.selfcarehero.nativeapp.domain.RescheduleTarget
import com.selfcarehero.nativeapp.domain.RoadmapStep
import com.selfcarehero.nativeapp.domain.TimeBlockLifecycleEngine
import com.selfcarehero.nativeapp.domain.TimeBlockTask
import com.selfcarehero.nativeapp.domain.TimeBlockingEngine
import com.selfcarehero.nativeapp.domain.UnplannedTimeLog
import com.selfcarehero.nativeapp.domain.WorkoutRoutineTemplate
import com.selfcarehero.nativeapp.ui.components.CairnIcons
import com.selfcarehero.nativeapp.ui.components.CairnPrimaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSecondaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSelectChip
import com.selfcarehero.nativeapp.ui.components.CairnSunkenBox
import com.selfcarehero.nativeapp.ui.components.CairnSwitch
import com.selfcarehero.nativeapp.ui.components.CairnTagBadge
import com.selfcarehero.nativeapp.ui.theme.CairnMonoFamily
import com.selfcarehero.nativeapp.ui.theme.LocalSanctuaryStyle
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.semantics.Role

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreateOrEditTimeBlockDialog(
    initialBlock: TimeBlockTask?,
    defaultDate: String,
    defaultStartTime: String,
    todayStr: String = DateTimeUtils.todayStr(),
    currentMinutes: Int = DateTimeUtils.parseTimeMinutes(DateTimeUtils.nowTimeStr()),
    startHour: Int = 6,
    endHour: Int = 23,
    categories: List<CategoryTag>,
    allTasks: List<TimeBlockTask> = emptyList(),
    systems: List<LifeSystem> = emptyList(),
    roadmapSteps: List<RoadmapStep> = emptyList(),
    measurableTargets: List<MeasurableTarget> = emptyList(),
    workoutTemplates: List<WorkoutRoutineTemplate> = emptyList(),
    relationshipContacts: List<RelationshipContact> = emptyList(),
    fieldbookGuides: List<FieldbookGuide> = emptyList(),
    onDismiss: () -> Unit,
    onSave: (TimeBlockTask) -> Unit,
    onStartBlock: ((String) -> Unit)? = null,
    onPauseBlock: ((String) -> Unit)? = null,
    onResumeBlock: ((String) -> Unit)? = null,
    onToggleComplete: ((String) -> Unit)? = null,
    onSkipBlock: ((String) -> Unit)? = null,
    onRescheduleBlock: ((String, RescheduleTarget) -> Unit)? = null,
    onOpenFocus: ((TimeBlockTask) -> Unit)? = null,
    onOpenFieldbookGuide: ((guideId: String, blockId: String) -> Unit)? = null,
    onOpenCheckIn: ((TimeBlockTask) -> Unit)? = null,
    onDeleteBlock: ((TimeBlockTask) -> Unit)? = null,
    onDuplicateBlock: ((TimeBlockTask) -> Unit)? = null,
    onPauseOrRetirePlan: ((blockId: String, action: String) -> Unit)? = null,
    onSplitBlock: ((TimeBlockTask) -> Unit)? = null
) {
    val style = LocalSanctuaryStyle.current
    val blockKey = initialBlock?.id ?: "new"
    var title by rememberSaveable(blockKey) { mutableStateOf(initialBlock?.title ?: "") }
    var category by rememberSaveable(blockKey) {
        mutableStateOf(initialBlock?.category?.ifBlank { null } ?: categories.firstOrNull()?.id ?: "deep-work")
    }
    var energy by rememberSaveable(blockKey) {
        mutableStateOf(TimeBlockLifecycleEngine.energyFromTags(initialBlock?.tags) ?: "medium")
    }
    var dateStr by rememberSaveable(blockKey) {
        mutableStateOf(initialBlock?.date?.takeIf { it.isNotBlank() } ?: defaultDate)
    }
    var placementMode by rememberSaveable(blockKey) {
        mutableStateOf(
            when {
                initialBlock?.isFlexible == true -> "flexible"
                initialBlock?.inTimeline == false -> "unscheduled"
                else -> "exact"
            }
        )
    }
    var startTime by rememberSaveable(blockKey) {
        mutableStateOf(initialBlock?.scheduledTime?.takeIf { it.isNotBlank() } ?: defaultStartTime)
    }
    var windowStart by rememberSaveable(blockKey) {
        mutableStateOf(initialBlock?.windowStart?.takeIf { it.isNotBlank() } ?: "09:00")
    }
    var windowEnd by rememberSaveable(blockKey) {
        mutableStateOf(initialBlock?.windowEnd?.takeIf { it.isNotBlank() } ?: "12:00")
    }
    var durationStr by rememberSaveable(blockKey) {
        mutableStateOf((initialBlock?.estimatedDurationMinutes ?: 30).toString())
    }
    var bufferMinutes by rememberSaveable(blockKey) { mutableStateOf(initialBlock?.bufferMinutes ?: 0) }
    var origin by rememberSaveable(blockKey) {
        mutableStateOf(initialBlock?.origin?.takeIf { it.isNotBlank() } ?: "scheduled")
    }
    var isProtectedRecovery by rememberSaveable(blockKey) {
        mutableStateOf(initialBlock?.isProtectedRecovery == true)
    }
    var showVariantsEditor by rememberSaveable(blockKey) {
        mutableStateOf(
            !initialBlock?.minimumTitle.isNullOrBlank() ||
                initialBlock?.minimumDurationMinutes != null ||
                !initialBlock?.stretchTitle.isNullOrBlank() ||
                initialBlock?.stretchDurationMinutes != null
        )
    }
    var activeScopeVariant by rememberSaveable(blockKey) {
        mutableStateOf(initialBlock?.activeScopeVariant ?: "standard")
    }
    var minimumTitle by rememberSaveable(blockKey) { mutableStateOf(initialBlock?.minimumTitle ?: "") }
    var minimumDurationStr by rememberSaveable(blockKey) {
        mutableStateOf(initialBlock?.minimumDurationMinutes?.toString() ?: "")
    }
    var stretchTitle by rememberSaveable(blockKey) { mutableStateOf(initialBlock?.stretchTitle ?: "") }
    var stretchDurationStr by rememberSaveable(blockKey) {
        mutableStateOf(initialBlock?.stretchDurationMinutes?.toString() ?: "")
    }
    var notes by rememberSaveable(blockKey) { mutableStateOf(initialBlock?.notes ?: "") }
    var linkedSystemId by rememberSaveable(blockKey) { mutableStateOf(initialBlock?.linkedSystemId ?: "") }
    var linkedEntityType by rememberSaveable(blockKey) { mutableStateOf(initialBlock?.linkedEntityType ?: "") }
    var linkedEntityId by rememberSaveable(blockKey) { mutableStateOf(initialBlock?.linkedEntityId ?: "") }
    var showImportActionPicker by rememberSaveable(blockKey) { mutableStateOf(false) }
    var reminderEnabled by rememberSaveable(blockKey) { mutableStateOf(initialBlock?.reminderEnabled ?: true) }
    var hardAlarmEnabled by rememberSaveable(blockKey) { mutableStateOf(initialBlock?.hardAlarmEnabled ?: false) }
    var validationError by remember(blockKey) { mutableStateOf<String?>(null) }
    var confirmDelete by remember(blockKey) { mutableStateOf(false) }

    val inTimeline = placementMode != "unscheduled"
    val isFlexible = placementMode == "flexible"

    val derivedInitial = remember(initialBlock, todayStr, currentMinutes) {
        initialBlock?.let {
            TimeBlockLifecycleEngine.deriveCanonicalBlockState(
                task = it,
                todayStr = todayStr,
                selectedDate = it.date.ifBlank { defaultDate },
                nowMinutes = currentMinutes
            )
        }
    }

    val parsedDuration = durationStr.toIntOrNull()
    val endsAtLabel = remember(placementMode, startTime, parsedDuration) {
        if (placementMode != "exact" || parsedDuration == null || parsedDuration < 5) {
            null
        } else if (TimeBlockLifecycleEngine.validateTimeBlockDraft("ok", true, startTime, parsedDuration) == null) {
            DateTimeUtils.calculateEndTime(startTime.trim(), parsedDuration)
        } else {
            null
        }
    }

    val conflictReport = remember(allTasks, dateStr, placementMode, startTime, parsedDuration, bufferMinutes, initialBlock?.id) {
        if (placementMode == "exact" && TimeBlockLifecycleEngine.isValidHHMM(startTime) && (parsedDuration ?: 0) >= 5) {
            TimeBlockLifecycleEngine.detectBlockDraftConflicts(
                tasks = allTasks,
                candidateDate = dateStr.ifBlank { defaultDate },
                candidateStartTime = startTime.trim(),
                candidateDurationMinutes = parsedDuration ?: 30,
                candidateBufferMinutes = bufferMinutes,
                excludeBlockId = initialBlock?.id
            )
        } else {
            null
        }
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (initialBlock == null) "New Time Block" else "Edit Time Block",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text,
                        modifier = Modifier.semantics { heading() }
                    )
                    if (derivedInitial != null) {
                        CairnTagBadge(text = derivedInitial.stateLabel, isEmber = true)
                    }
                }

                if (validationError != null) {
                    Surface(
                        shape = RoundedCornerShape(style.smallCorner),
                        color = style.dangerSoft,
                        border = BorderStroke(1.dp, style.danger.copy(alpha = 0.55f)),
                        tonalElevation = 0.dp
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(CairnIcons.AlertTriangle, contentDescription = null, tint = style.danger, modifier = Modifier.size(18.dp))
                            Text(
                                text = validationError.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = style.danger,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it
                        if (validationError != null) validationError = null
                    },
                    label = { Text("Block Objective") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                val importableSteps = remember(roadmapSteps) { roadmapSteps.filter { !it.isCompleted }.take(4) }
                val importableTargets = remember(measurableTargets) { measurableTargets.filter { it.status == "active" && it.isReductionTarget != true }.take(4) }
                val importableWorkouts = remember(workoutTemplates) { workoutTemplates.take(3) }
                val importableContacts = remember(relationshipContacts) { relationshipContacts.take(3) }
                val importableFieldbook = remember(fieldbookGuides) { fieldbookGuides.filter { !it.archived }.take(5) }
                val hasImportables = importableSteps.isNotEmpty() || importableTargets.isNotEmpty() || importableWorkouts.isNotEmpty() || importableContacts.isNotEmpty() || importableFieldbook.isNotEmpty()
                if (initialBlock == null && hasImportables) {
                    CairnSunkenBox(contentPadding = PaddingValues(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "Import Planned Action (Syncs on Complete)",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = style.text
                                )
                                if (linkedEntityType.isNotBlank() && linkedEntityId.isNotBlank()) {
                                    Text(
                                        "Linked: $linkedEntityType · auto-updates hub when done",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = style.emberText
                                    )
                                }
                            }
                            CairnSecondaryButton(
                                onClick = { showImportActionPicker = !showImportActionPicker },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(if (showImportActionPicker) "Hide" else "Browse", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        if (showImportActionPicker) {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                importableSteps.forEach { st ->
                                    CairnSelectChip(
                                        label = "Step: ${st.title.take(26)}",
                                        selected = linkedEntityType == "roadmap_step" && linkedEntityId == st.id,
                                        onClick = {
                                            title = st.title
                                            durationStr = (st.durationMinutes ?: 30).toString()
                                            category = categories.firstOrNull { it.id == "learning" }?.id ?: category
                                            linkedEntityType = "roadmap_step"
                                            linkedEntityId = st.id
                                            validationError = null
                                        },
                                        isEmberHighlight = true
                                    )
                                }
                                importableTargets.forEach { tgt ->
                                    CairnSelectChip(
                                        label = "Target: ${tgt.title.take(24)}",
                                        selected = linkedEntityType == "target" && linkedEntityId == tgt.id,
                                        onClick = {
                                            title = tgt.title
                                            durationStr = "25"
                                            linkedEntityType = "target"
                                            linkedEntityId = tgt.id
                                            validationError = null
                                        },
                                        isEmberHighlight = true
                                    )
                                }
                                importableWorkouts.forEach { wt ->
                                    CairnSelectChip(
                                        label = "Workout: ${wt.name.take(22)}",
                                        selected = linkedEntityType == "workout_template" && linkedEntityId == wt.id,
                                        onClick = {
                                            title = wt.name
                                            durationStr = wt.estimatedMinutes.coerceIn(10, 120).toString()
                                            category = categories.firstOrNull { it.id == "health" }?.id ?: category
                                            linkedEntityType = "workout_template"
                                            linkedEntityId = wt.id
                                            validationError = null
                                        },
                                        isEmberHighlight = true
                                    )
                                }
                                importableContacts.forEach { rel ->
                                    CairnSelectChip(
                                        label = "Check-in: ${rel.name}",
                                        selected = linkedEntityType == "relationship" && linkedEntityId == rel.id,
                                        onClick = {
                                            title = "Check in with ${rel.name}"
                                            durationStr = "15"
                                            linkedEntityType = "relationship"
                                            linkedEntityId = rel.id
                                            validationError = null
                                        },
                                        isEmberHighlight = true
                                    )
                                }
                                importableFieldbook.forEach { fb ->
                                    CairnSelectChip(
                                        label = "Fieldbook: ${fb.title.take(24)}",
                                        selected = linkedEntityType == "fieldbook" && linkedEntityId == fb.id,
                                        onClick = {
                                            title = fb.title
                                            durationStr = fb.estimatedMinutes.coerceIn(5, 180).toString()
                                            category = categories.firstOrNull { it.id == "learning" }?.id ?: category
                                            linkedEntityType = "fieldbook"
                                            linkedEntityId = fb.id
                                            validationError = null
                                        },
                                        isEmberHighlight = true
                                    )
                                }
                                if (linkedEntityId.isNotBlank()) {
                                    CairnSelectChip(
                                        label = "Clear Link",
                                        selected = false,
                                        onClick = {
                                            linkedEntityType = ""
                                            linkedEntityId = ""
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                Text("Placement", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = style.text)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf(
                        "exact" to "Exact Slot",
                        "flexible" to "Flexible Window",
                        "unscheduled" to "Unscheduled Pool"
                    ).forEach { (id, lbl) ->
                        CairnSelectChip(
                            label = lbl,
                            selected = placementMode == id,
                            onClick = { placementMode = id; validationError = null },
                            isEmberHighlight = true
                        )
                    }
                }

                if (placementMode == "exact") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = dateStr,
                            onValueChange = { dateStr = it; validationError = null },
                            label = { Text("Date YYYY-MM-DD") },
                            singleLine = true,
                            modifier = Modifier.weight(1.1f)
                        )
                        OutlinedTextField(
                            value = startTime,
                            onValueChange = { startTime = it; validationError = null },
                            label = { Text("Start HH:mm") },
                            singleLine = true,
                            modifier = Modifier.weight(0.9f)
                        )
                    }
                    if (endsAtLabel != null) {
                        Text(
                            text = "Planned slot: ${startTime.trim()} - $endsAtLabel" +
                                if (bufferMinutes > 0) " (+${bufferMinutes}m buffer)" else "",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                            color = style.emberText,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    if (conflictReport != null && (conflictReport.hasOverlap || conflictReport.hasBufferCollision)) {
                        Surface(
                            shape = RoundedCornerShape(style.smallCorner),
                            color = style.warnSoft,
                            border = BorderStroke(1.dp, style.warn.copy(alpha = 0.55f)),
                            tonalElevation = 0.dp
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(10.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(CairnIcons.AlertTriangle, contentDescription = null, tint = style.warn, modifier = Modifier.size(18.dp))
                                Text(
                                    text = "${conflictReport.explanation}. Adjust time, tap Next Free Slot, or save intentionally.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = style.text
                                )
                            }
                        }
                    }

                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("07:00", "09:00", "11:00", "13:00", "15:00", "18:00", "20:00").forEach { preset ->
                            CairnSelectChip(
                                label = preset,
                                selected = startTime == preset,
                                onClick = { startTime = preset; validationError = null },
                                isEmberHighlight = true
                            )
                        }
                    }

                    CairnSecondaryButton(
                        onClick = {
                            val dur = (durationStr.toIntOrNull() ?: 30).coerceAtLeast(5)
                            val slot = TimeBlockLifecycleEngine.findNextFreeTimeSlot(
                                tasks = allTasks,
                                selectedDate = dateStr.ifBlank { defaultDate },
                                durationMinutes = dur,
                                todayStr = todayStr,
                                nowMinutes = currentMinutes,
                                startHour = startHour,
                                endHour = endHour,
                                excludeBlockId = initialBlock?.id
                            )
                            if (slot != null) {
                                startTime = slot.startTime
                                validationError = null
                            } else {
                                validationError = "No open ${dur}m slot left on ${dateStr.ifBlank { defaultDate }}."
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(CairnIcons.Sparkles, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Find Next Free Slot")
                    }
                } else if (placementMode == "flexible") {
                    OutlinedTextField(
                        value = dateStr,
                        onValueChange = { dateStr = it; validationError = null },
                        label = { Text("Date YYYY-MM-DD") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = windowStart,
                            onValueChange = { windowStart = it; validationError = null },
                            label = { Text("Window start") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = windowEnd,
                            onValueChange = { windowEnd = it; validationError = null },
                            label = { Text("Window end") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Text(
                        text = "Flexible windows stay fluid inside $windowStart–$windowEnd without pinning to an exact minute.",
                        style = MaterialTheme.typography.labelSmall,
                        color = style.text2
                    )
                }

                OutlinedTextField(
                    value = durationStr,
                    onValueChange = {
                        durationStr = it.filter { ch -> ch.isDigit() }
                        if (validationError != null) validationError = null
                    },
                    label = { Text("Planned Duration (minutes)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(5, 15, 25, 30, 45, 60, 90).forEach { m ->
                        CairnSelectChip(
                            label = "${m}m",
                            selected = durationStr == m.toString(),
                            onClick = { durationStr = m.toString(); validationError = null },
                            isEmberHighlight = true
                        )
                    }
                }

                Text("Transition Buffer After Block", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = style.text)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(0, 5, 10, 15, 30).forEach { buf ->
                        CairnSelectChip(
                            label = if (buf == 0) "No buffer" else "+${buf}m",
                            selected = bufferMinutes == buf,
                            onClick = { bufferMinutes = buf }
                        )
                    }
                }

                Text("Origin", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = style.text)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        "scheduled" to "Scheduled",
                        "unscheduled" to "Unscheduled",
                        "recovery" to "Recovery",
                        "spontaneous" to "Spontaneous"
                    ).forEach { (id, lbl) ->
                        CairnSelectChip(
                            label = lbl,
                            selected = origin == id,
                            onClick = { origin = id }
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Protected Recovery Space", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = style.text)
                        Text("Guarded breathing room on timeline", style = MaterialTheme.typography.labelSmall, color = style.text2)
                    }
                    CairnSwitch(
                        checked = isProtectedRecovery,
                        onCheckedChange = { isProtectedRecovery = it },
                        contentDescriptionLabel = "Protected Recovery Space"
                    )
                }

                CairnSecondaryButton(
                    onClick = { showVariantsEditor = !showVariantsEditor },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (showVariantsEditor) "Hide Min / Std / Stretch Scope" else "Configure Min / Std / Stretch Scope", style = MaterialTheme.typography.labelSmall)
                }

                if (showVariantsEditor) {
                    CairnSunkenBox {
                        Text("Active Scope Variant", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = style.text)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("minimum" to "Min", "standard" to "Standard", "stretch" to "Stretch").forEach { (k, lbl) ->
                                CairnSelectChip(
                                    label = lbl,
                                    selected = activeScopeVariant == k,
                                    onClick = { activeScopeVariant = k },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = minimumTitle,
                                onValueChange = { minimumTitle = it },
                                label = { Text("Minimum step title") },
                                singleLine = true,
                                modifier = Modifier.weight(1.4f)
                            )
                            OutlinedTextField(
                                value = minimumDurationStr,
                                onValueChange = { minimumDurationStr = it.filter { ch -> ch.isDigit() }.take(3) },
                                label = { Text("Min m") },
                                singleLine = true,
                                modifier = Modifier.weight(0.6f)
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = stretchTitle,
                                onValueChange = { stretchTitle = it },
                                label = { Text("Stretch step title") },
                                singleLine = true,
                                modifier = Modifier.weight(1.4f)
                            )
                            OutlinedTextField(
                                value = stretchDurationStr,
                                onValueChange = { stretchDurationStr = it.filter { ch -> ch.isDigit() }.take(3) },
                                label = { Text("Stretch m") },
                                singleLine = true,
                                modifier = Modifier.weight(0.6f)
                            )
                        }
                    }
                }

                Text("Energy Demand", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = style.text)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        Triple("low", "Low", CairnIcons.Wind),
                        Triple("medium", "Medium", CairnIcons.Target),
                        Triple("high", "High", CairnIcons.Flame),
                        Triple("recovery", "Recovery", CairnIcons.Sprout)
                    ).forEach { (id, lbl, energyIcon) ->
                        CairnSelectChip(label = lbl, selected = energy == id, onClick = { energy = id }, icon = energyIcon)
                    }
                }

                Text("Category", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = style.text)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    categories.filter { it.isArchived != true }.forEach { cat ->
                        CairnSelectChip(
                            label = cat.name,
                            selected = category == cat.id,
                            onClick = { category = cat.id },
                            icon = CairnIcons.forEmojiOrKey(cat.icon),
                            isEmberHighlight = true
                        )
                    }
                }

                if (systems.isNotEmpty()) {
                    Text("Link Life System (Optional)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = style.text)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        CairnSelectChip(
                            label = "None",
                            selected = linkedSystemId.isBlank(),
                            onClick = { linkedSystemId = "" }
                        )
                        systems.filter { it.status != "archived" }.take(6).forEach { sys ->
                            CairnSelectChip(
                                label = "${sys.icon} ${sys.name}",
                                selected = linkedSystemId == sys.id,
                                onClick = { linkedSystemId = sys.id }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Planned Notes / Context") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                HorizontalDivider(thickness = 1.dp, color = style.line)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Text("Notification Reminder", style = MaterialTheme.typography.bodyMedium, color = style.text)
                    CairnSwitch(
                        checked = reminderEnabled,
                        onCheckedChange = { reminderEnabled = it },
                        contentDescriptionLabel = "Notification Reminder"
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Hard Lockscreen Alarm", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = style.text)
                        Text("Fires full-screen alarm at block start", style = MaterialTheme.typography.labelSmall, color = style.text2)
                    }
                    CairnSwitch(
                        checked = hardAlarmEnabled,
                        onCheckedChange = { hardAlarmEnabled = it },
                        contentDescriptionLabel = "Hard Lockscreen Alarm"
                    )
                }

                if (initialBlock != null && derivedInitial != null) {
                    HorizontalDivider(thickness = 1.dp, color = style.line)
                    Text("Lifecycle & Quick Reschedule", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = style.text)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (derivedInitial.canonicalState != CanonicalBlockState.COMPLETED) {
                            if (derivedInitial.isPaused) {
                                onResumeBlock?.let { resumeCb ->
                                    CairnSecondaryButton(
                                        onClick = { resumeCb(initialBlock.id); onDismiss() },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Icon(CairnIcons.Play, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Resume", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            } else if (derivedInitial.canonicalState == CanonicalBlockState.ACTIVE) {
                                onPauseBlock?.let { pauseCb ->
                                    CairnSecondaryButton(
                                        onClick = { pauseCb(initialBlock.id); onDismiss() },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Icon(CairnIcons.Pause, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Pause", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            } else {
                                onStartBlock?.let { startCb ->
                                    CairnSecondaryButton(
                                        onClick = { startCb(initialBlock.id); onDismiss() },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Icon(CairnIcons.Play, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Start Now", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }

                        onOpenFocus?.let { focusCb ->
                            CairnSecondaryButton(
                                onClick = { focusCb(initialBlock); onDismiss() },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Icon(CairnIcons.Timer, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Focus Timer", style = MaterialTheme.typography.labelSmall)
                            }
                        }

                        if (initialBlock.linkedEntityType == "fieldbook" && !initialBlock.linkedEntityId.isNullOrBlank()) {
                            onOpenFieldbookGuide?.let { openFb ->
                                CairnPrimaryButton(
                                    onClick = {
                                        onDismiss()
                                        openFb(initialBlock.linkedEntityId, initialBlock.id)
                                    },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Icon(CairnIcons.BookOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Step-by-Step Guide", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }

                        onToggleComplete?.let { doneCb ->
                            CairnSecondaryButton(
                                onClick = { doneCb(initialBlock.id); onDismiss() },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Icon(CairnIcons.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    if (derivedInitial.canonicalState == CanonicalBlockState.COMPLETED) "Reopen" else "Complete",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }

                        onOpenCheckIn?.let { checkInCb ->
                            CairnSecondaryButton(
                                onClick = { onDismiss(); checkInCb(initialBlock) },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                            ) { Text("Check In", style = MaterialTheme.typography.labelSmall) }
                        }

                        if (derivedInitial.canonicalState != CanonicalBlockState.SKIPPED) {
                            onSkipBlock?.let { skipCb ->
                                CairnSecondaryButton(
                                    onClick = { skipCb(initialBlock.id); onDismiss() },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Icon(CairnIcons.SkipNext, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Skip", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }

                        onRescheduleBlock?.let { reschedCb ->
                            CairnSecondaryButton(
                                onClick = {
                                    reschedCb(
                                        initialBlock.id,
                                        RescheduleTarget.NextFree(
                                            dateStr = dateStr.ifBlank { defaultDate },
                                            nowMinutes = currentMinutes,
                                            todayStr = todayStr,
                                            startHour = startHour,
                                            endHour = endHour
                                        )
                                    )
                                    onDismiss()
                                },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                            ) { Text("Next Free", style = MaterialTheme.typography.labelSmall) }

                            if (initialBlock.inTimeline) {
                                CairnSecondaryButton(
                                    onClick = {
                                        reschedCb(initialBlock.id, RescheduleTarget.OffsetMinutes(30, todayStr))
                                        onDismiss()
                                    },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                ) { Text("+30m", style = MaterialTheme.typography.labelSmall) }
                            }

                            CairnSecondaryButton(
                                onClick = {
                                    reschedCb(initialBlock.id, RescheduleTarget.Tomorrow(todayStr = todayStr))
                                    onDismiss()
                                },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                            ) { Text("Tomorrow", style = MaterialTheme.typography.labelSmall) }

                            if (initialBlock.inTimeline) {
                                CairnSecondaryButton(
                                    onClick = {
                                        reschedCb(initialBlock.id, RescheduleTarget.Unscheduled)
                                        onDismiss()
                                    },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                ) { Text("Move to Pool", style = MaterialTheme.typography.labelSmall) }
                            }
                            onDuplicateBlock?.let { dupCb ->
                                CairnSecondaryButton(
                                    onClick = { dupCb(initialBlock); onDismiss() },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                ) { Text("Duplicate", style = MaterialTheme.typography.labelSmall) }
                            }

                            if (initialBlock.estimatedDurationMinutes >= 10) {
                                onSplitBlock?.let { splitCb ->
                                    CairnSecondaryButton(
                                        onClick = { splitCb(initialBlock); onDismiss() },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                    ) { Text("Split 1/2", style = MaterialTheme.typography.labelSmall) }
                                }
                            }

                            onPauseOrRetirePlan?.let { prCb ->
                                CairnSecondaryButton(
                                    onClick = { prCb(initialBlock.id, "pause"); onDismiss() },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                ) { Text("Pause Plan", style = MaterialTheme.typography.labelSmall) }

                                CairnSecondaryButton(
                                    onClick = { prCb(initialBlock.id, "retire"); onDismiss() },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                ) { Text("Retire Plan", style = MaterialTheme.typography.labelSmall) }
                            }
                        }
                    }

                    if (onDeleteBlock != null) {
                        if (!confirmDelete) {
                            CairnSecondaryButton(
                                onClick = { confirmDelete = true },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(CairnIcons.Trash2, contentDescription = null, tint = style.danger, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Remove Block", color = style.danger)
                            }
                        } else {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                CairnSecondaryButton(
                                    onClick = { confirmDelete = false },
                                    modifier = Modifier.weight(1f)
                                ) { Text("Keep") }
                                CairnPrimaryButton(
                                    onClick = { onDeleteBlock(initialBlock); onDismiss() },
                                    containerColor = style.danger,
                                    contentColor = style.onPrimary,
                                    modifier = Modifier.weight(1f)
                                ) { Text("Confirm Remove") }
                            }
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    CairnSecondaryButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f)
                    ) { Text("Cancel") }
                    CairnPrimaryButton(
                        onClick = {
                            val dur = durationStr.toIntOrNull()
                            val cleanStart = startTime.trim()
                            val validateExact = placementMode == "exact"
                            if (placementMode == "flexible" && (!TimeBlockLifecycleEngine.isValidHHMM(windowStart) || !TimeBlockLifecycleEngine.isValidHHMM(windowEnd))) {
                                validationError = "Enter valid HH:mm flexible window bounds (e.g. 09:00 and 12:00)."
                                return@CairnPrimaryButton
                            }
                            val error = TimeBlockLifecycleEngine.validateTimeBlockDraft(
                                title = title,
                                inTimeline = validateExact,
                                scheduledTime = cleanStart,
                                durationMinutes = dur
                            )
                            if (error != null) {
                                validationError = error
                                return@CairnPrimaryButton
                            }
                            val safeDur = (dur ?: 30).coerceIn(5, 480)
                            val plannedEnd = if (validateExact) DateTimeUtils.calculateEndTime(cleanStart, safeDur) else null
                            val nextTags = TimeBlockLifecycleEngine.withEnergyTag(initialBlock?.tags, energy)
                            val block = (initialBlock ?: TimeBlockTask(id = DateTimeUtils.nextUniqueId("tb"))).copy(
                                title = title.trim(),
                                category = category,
                                estimatedDurationMinutes = safeDur,
                                actualDurationMinutes = initialBlock?.actualDurationMinutes?.takeIf { it > 0 } ?: safeDur,
                                scheduledTime = if (validateExact) cleanStart else "",
                                plannedEndTime = plannedEnd,
                                date = dateStr.trim().ifBlank { defaultDate },
                                inTimeline = inTimeline,
                                notes = notes.trim().takeIf { it.isNotEmpty() },
                                linkedSystemId = linkedSystemId.takeIf { it.isNotBlank() },
                                linkedEntityType = linkedEntityType.ifBlank { null },
                                linkedEntityId = linkedEntityId.ifBlank { null },
                                tags = nextTags.takeIf { it.isNotEmpty() },
                                reminderEnabled = reminderEnabled,
                                hardAlarmEnabled = hardAlarmEnabled,
                                isFlexible = if (isFlexible) true else null,
                                windowStart = if (isFlexible) windowStart.trim() else null,
                                windowEnd = if (isFlexible) windowEnd.trim() else null,
                                origin = origin,
                                bufferMinutes = bufferMinutes.takeIf { it > 0 },
                                isProtectedRecovery = if (isProtectedRecovery) true else null,
                                standardTitle = title.trim(),
                                standardDurationMinutes = safeDur,
                                minimumTitle = minimumTitle.trim().ifBlank { null },
                                minimumDurationMinutes = minimumDurationStr.toIntOrNull()?.coerceIn(5, 240),
                                stretchTitle = stretchTitle.trim().ifBlank { null },
                                stretchDurationMinutes = stretchDurationStr.toIntOrNull()?.coerceIn(5, 480),
                                activeScopeVariant = activeScopeVariant
                            )
                            onSave(block)
                            onDismiss()
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("Save Block") }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EndOfBlockCheckInDialog(
    block: TimeBlockTask,
    onDismiss: () -> Unit,
    onSubmit: (outcome: String, actualDurationMinutes: Int, actualActivity: String?, actualNotes: String?, contextReason: String?) -> Unit
) {
    val style = LocalSanctuaryStyle.current
    val pva = remember(block) { TimeBlockingEngine.computeTaskPlannedVsActual(block) }
    val outcomes = listOf(
        "completed" to "Completed",
        "overran" to "Overran",
        "partly_done" to "Partly Done",
        "replaced" to "Replaced",
        "blocked" to "Blocked",
        "postponed" to "Postponed",
        "abandoned" to "Abandoned",
        "not_started" to "Not Started",
        "skipped" to "Skipped",
        "interrupted" to "Interrupted",
        "rescheduled" to "Rescheduled"
    )
    var outcome by remember { mutableStateOf(block.outcome ?: "completed") }
    var actualDurStr by remember { mutableStateOf((block.actualDurationMinutes.takeIf { it > 0 } ?: block.estimatedDurationMinutes).toString()) }
    var actualActivity by remember { mutableStateOf(block.actualActivity ?: block.title) }
    var contextReason by remember { mutableStateOf(block.contextReason ?: "") }
    var actualNotes by remember { mutableStateOf(block.actualNotes ?: block.notes ?: "") }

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
                Text("⏱️ Accountability Check-In", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, color = style.text)
                CairnSunkenBox {
                    Text(block.title, fontWeight = FontWeight.SemiBold, color = style.text)
                    Text(
                        "Planned: ${pva.plannedStartTime}–${pva.plannedEndTime} (${pva.plannedDurationMinutes}m) · Variance: ${pva.differenceLabel}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                        color = style.text2
                    )
                }

                Text("Execution Outcome", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = style.text)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    outcomes.forEach { (id, label) ->
                        CairnSelectChip(
                            label = label,
                            selected = outcome == id,
                            onClick = { outcome = id },
                            isEmberHighlight = true
                        )
                    }
                }

                OutlinedTextField(
                    value = actualDurStr,
                    onValueChange = { actualDurStr = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Actual Minutes Spent") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = actualActivity,
                    onValueChange = { actualActivity = it },
                    label = { Text("Actual Activity Executed") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = contextReason,
                    onValueChange = { contextReason = it },
                    label = { Text("Context / Blocker Reason (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = actualNotes,
                    onValueChange = { actualNotes = it },
                    label = { Text("Reflection & Actual Notes") },
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    CairnSecondaryButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Cancel") }
                    CairnPrimaryButton(
                        onClick = {
                            val dur = (actualDurStr.toIntOrNull() ?: block.estimatedDurationMinutes).coerceAtLeast(1)
                            onSubmit(outcome, dur, actualActivity, actualNotes, contextReason)
                            onDismiss()
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("Log Check-In") }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ConsecutiveRangeSplitDialog(
    defaultDate: String,
    categories: List<CategoryTag>,
    onDismiss: () -> Unit,
    onSplit: (dateStr: String, startTime: String, segments: List<ConsecutiveBlockSegmentInput>) -> Unit
) {
    val style = LocalSanctuaryStyle.current
    var startTime by remember { mutableStateOf("09:00") }
    val segments = remember {
        mutableStateListOf(
            ConsecutiveBlockSegmentInput(title = "Deep Focus Segment", durationMinutes = 25, category = "deep-work"),
            ConsecutiveBlockSegmentInput(title = "Active Unwind", durationMinutes = 10, category = "recovery")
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
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(CairnIcons.Zap, contentDescription = null, tint = style.emberText, modifier = Modifier.size(20.dp))
                    Text("Split Consecutive Range", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, color = style.text)
                }
                Text("Build chained back-to-back blocks starting from a single time.", style = MaterialTheme.typography.bodySmall, color = style.text2)
                OutlinedTextField(
                    value = startTime,
                    onValueChange = { startTime = it },
                    label = { Text("Series Start Time (HH:mm)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                segments.forEachIndexed { idx, seg ->
                    CairnSunkenBox {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Text("Block #${idx + 1}", fontWeight = FontWeight.SemiBold, color = style.text)
                            if (segments.size > 1) {
                                IconButton(onClick = { if (segments.size > 1 && idx in segments.indices) segments.removeAt(idx) }) {
                                    Icon(CairnIcons.Trash2, contentDescription = "Remove segment", tint = style.text2, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                        OutlinedTextField(
                            value = seg.title,
                            onValueChange = { segments[idx] = seg.copy(title = it) },
                            label = { Text("Title") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            listOf(10, 15, 25, 45).forEach { mins ->
                                CairnSelectChip(
                                    label = "${mins}m",
                                    selected = seg.durationMinutes == mins,
                                    onClick = { segments[idx] = seg.copy(durationMinutes = mins) },
                                    modifier = Modifier.weight(1f),
                                    isEmberHighlight = true
                                )
                            }
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            categories.take(4).forEach { cat ->
                                CairnSelectChip(
                                    label = "${cat.icon} ${cat.id}",
                                    selected = seg.category == cat.id,
                                    onClick = { segments[idx] = seg.copy(category = cat.id) }
                                )
                            }
                        }
                    }
                }

                CairnSecondaryButton(
                    onClick = {
                        segments.add(ConsecutiveBlockSegmentInput(title = "Next Block", durationMinutes = 20, category = "deep-work"))
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(CairnIcons.Plus, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(4.dp))
                    Text("Add Chained Segment")
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    CairnSecondaryButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Cancel") }
                    CairnPrimaryButton(
                        onClick = {
                            onSplit(defaultDate, startTime.ifBlank { "09:00" }, segments.toList())
                            onDismiss()
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("Create Series") }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UnplannedTimeLogDialog(
    dateStr: String,
    plannedTasks: List<TimeBlockTask>,
    categories: List<CategoryTag>,
    initialLog: UnplannedTimeLog? = null,
    initialOriginBlockId: String? = null,
    connectedTasks: List<ConnectedTask> = emptyList(),
    nodes: List<NodeItem> = emptyList(),
    onDismiss: () -> Unit,
    onSave: (startTime: String, endTime: String, title: String, category: String, notes: String?) -> Unit = { _, _, _, _, _ -> },
    onSaveDraft: ((TimeBlockLifecycleEngine.PastTimeLogDraft) -> Unit)? = null,
    onDelete: ((String) -> Unit)? = null
) {
    val style = LocalSanctuaryStyle.current
    val logKey = "${initialLog?.id ?: "new"}|${initialOriginBlockId ?: ""}|$dateStr"
    val prelinkedBlock = remember(initialOriginBlockId, plannedTasks) {
        initialOriginBlockId?.let { id -> plannedTasks.firstOrNull { it.id == id } }
    }
    val initialNormalized = remember(initialLog, dateStr) {
        initialLog?.let { TimeBlockLifecycleEngine.normalizePastTimeLog(it, todayStr = dateStr) }
    }
    val isEditing = initialNormalized != null

    var title by rememberSaveable(logKey) {
        mutableStateOf(initialNormalized?.title ?: prelinkedBlock?.title ?: "")
    }
    var timePrecision by rememberSaveable(logKey) {
        mutableStateOf(initialNormalized?.timePrecision ?: "approximate")
    }
    var timePeriod by rememberSaveable(logKey) {
        mutableStateOf(initialNormalized?.timePeriod ?: "anytime")
    }
    var durationStr by rememberSaveable(logKey) {
        mutableStateOf(
            (initialNormalized?.durationMinutes ?: prelinkedBlock?.estimatedDurationMinutes ?: 30)
                .coerceIn(5, 1440)
                .toString()
        )
    }
    var startTime by rememberSaveable(logKey) {
        mutableStateOf(
            initialNormalized?.startTime?.takeIf { TimeBlockLifecycleEngine.isValidHHMM(it) }
                ?: prelinkedBlock?.scheduledTime?.takeIf { TimeBlockLifecycleEngine.isValidHHMM(it) }
                ?: ""
        )
    }
    var endTime by rememberSaveable(logKey) {
        mutableStateOf(
            initialNormalized?.endTime?.takeIf { TimeBlockLifecycleEngine.isValidHHMM(it) }
                ?: prelinkedBlock?.plannedEndTime?.takeIf { TimeBlockLifecycleEngine.isValidHHMM(it) }
                ?: ""
        )
    }
    var origin by rememberSaveable(logKey) {
        mutableStateOf(
            initialNormalized?.origin
                ?: if (prelinkedBlock != null) "planned" else "unscheduled"
        )
    }
    var linkedBlockId by rememberSaveable(logKey) {
        mutableStateOf(initialNormalized?.linkedBlockId ?: prelinkedBlock?.id ?: "")
    }
    var linkedTaskId by rememberSaveable(logKey) {
        mutableStateOf(initialNormalized?.linkedTaskId ?: "")
    }
    var whatWasDone by rememberSaveable(logKey) {
        mutableStateOf(initialNormalized?.whatWasDone ?: "")
    }
    var outcome by rememberSaveable(logKey) {
        mutableStateOf(initialNormalized?.outcome ?: "completed")
    }
    var partialPercentStr by rememberSaveable(logKey) {
        mutableStateOf(initialNormalized?.partialCompletionPercent?.toString() ?: "")
    }
    var interrupted by rememberSaveable(logKey) {
        mutableStateOf(initialNormalized?.interrupted == true)
    }
    var frictionTagsCsv by rememberSaveable(logKey) {
        mutableStateOf(initialNormalized?.frictionTags.orEmpty().joinToString(","))
    }
    var frictionReason by rememberSaveable(logKey) {
        mutableStateOf(initialNormalized?.frictionReason ?: "")
    }
    var nextAdjustment by rememberSaveable(logKey) {
        mutableStateOf(initialNormalized?.nextAdjustment ?: "")
    }
    var category by rememberSaveable(logKey) {
        mutableStateOf(
            initialNormalized?.category?.ifBlank { null }
                ?: prelinkedBlock?.category?.ifBlank { null }
                ?: "admin"
        )
    }
    var notes by rememberSaveable(logKey) {
        mutableStateOf(initialNormalized?.notes ?: "")
    }
    var energyBefore by rememberSaveable(logKey) {
        mutableStateOf(initialNormalized?.energyBefore ?: "")
    }
    var energyAfter by rememberSaveable(logKey) {
        mutableStateOf(initialNormalized?.energyAfter ?: "")
    }
    var validationError by remember(logKey) { mutableStateOf<String?>(null) }
    var confirmDelete by remember(logKey) { mutableStateOf(false) }

    val selectedFrictionTags = remember(frictionTagsCsv) {
        frictionTagsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
    }
    val parsedDuration = durationStr.trim().toIntOrNull() ?: 0

    val sameDayPlannedBlocks = remember(plannedTasks, dateStr) {
        TimeBlockingEngine.sortTimeBlockTasksChronologically(
            plannedTasks.filter { it.date == dateStr && it.inTimeline }
        )
    }
    val existingTaskOptions = remember(plannedTasks, connectedTasks, nodes) {
        val list = mutableListOf<Triple<String, String, String>>() // id, label, categoryHint
        plannedTasks.filter { !it.inTimeline }.take(12).forEach { b ->
            list.add(Triple(b.id, "Unscheduled block: ${b.title}", b.category))
        }
        connectedTasks.filter { it.status != "done" }.take(12).forEach { t ->
            list.add(Triple(t.id, "Task: ${t.title}", "deep-work"))
        }
        nodes.filter { it.isArchived != true && it.n.isNotBlank() }.take(10).forEach { n ->
            list.add(Triple(n.id, "Practice: ${n.n}", "health"))
        }
        list
    }

    val linkResolution = remember(initialNormalized, origin, linkedBlockId, linkedTaskId, plannedTasks, connectedTasks, nodes) {
        val probe = UnplannedTimeLog(
            origin = origin,
            linkedBlockId = linkedBlockId.ifBlank { null },
            linkedTaskId = linkedTaskId.ifBlank { null }
        )
        TimeBlockLifecycleEngine.resolvePastTimeLinkStatus(
            log = probe,
            blocks = plannedTasks,
            tasks = connectedTasks,
            nodes = nodes
        )
    }

    val overlap = remember(dateStr, timePrecision, startTime, endTime, parsedDuration, plannedTasks) {
        if (timePrecision == "exact" && TimeBlockLifecycleEngine.isValidHHMM(startTime)) {
            TimeBlockingEngine.checkUnplannedTimeOverlap(
                date = dateStr,
                startTime = startTime.trim(),
                endTime = endTime.trim(),
                durationMinutes = parsedDuration.coerceIn(5, 1440),
                plannedTasks = plannedTasks
            )
        } else {
            TimeBlockingEngine.checkUnplannedTimeOverlap(
                date = dateStr,
                startTime = "",
                plannedTasks = emptyList()
            )
        }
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
                    text = if (isEditing) "Edit Past Time Log" else "Log Past Time",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text,
                    modifier = Modifier.semantics { heading() }
                )
                Text(
                    text = "Record what actually happened on ${DateTimeUtils.getDayLabel(dateStr)} without modifying planned blocks.",
                    style = MaterialTheme.typography.bodySmall,
                    color = style.text2
                )

                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it
                        validationError = null
                    },
                    label = { Text("What happened? *") },
                    placeholder = { Text("e.g., Client call, deep reading, walk") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // Precision Toggle: Approximate Window vs Exact Times
                Text("Time precision", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = style.text)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf(
                        "approximate" to "Approximate window",
                        "exact" to "Exact times"
                    ).forEach { (id, label) ->
                        CairnSelectChip(
                            label = label,
                            selected = timePrecision == id,
                            onClick = {
                                timePrecision = id
                                validationError = null
                                if (id == "exact" && startTime.isBlank()) {
                                    startTime = "14:00"
                                    endTime = DateTimeUtils.calculateEndTime("14:00", (durationStr.toIntOrNull() ?: 30).coerceIn(5, 1440))
                                }
                            },
                            modifier = Modifier.weight(1f),
                            isEmberHighlight = true
                        )
                    }
                }

                if (timePrecision == "approximate") {
                    Text("Time of day", style = MaterialTheme.typography.labelSmall, color = style.text2)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("morning", "afternoon", "evening", "night", "anytime").forEach { period ->
                            CairnSelectChip(
                                label = TimeBlockLifecycleEngine.formatPastTimePeriodLabel(period),
                                selected = timePeriod == period,
                                onClick = { timePeriod = period }
                            )
                        }
                    }
                    Text(
                        text = "Counts toward daily time totals without fabricating clock timestamps on your timeline.",
                        style = MaterialTheme.typography.labelSmall,
                        color = style.text2
                    )
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = startTime,
                            onValueChange = { raw ->
                                startTime = raw
                                validationError = null
                                val endClean = endTime.trim()
                                if (TimeBlockLifecycleEngine.isValidHHMM(raw) && TimeBlockLifecycleEngine.isValidHHMM(endClean)) {
                                    val sM = DateTimeUtils.parseTimeMinutes(raw.trim())
                                    val eM = DateTimeUtils.parseTimeMinutes(endClean)
                                    if (eM > sM) {
                                        durationStr = (eM - sM).coerceIn(5, 1440).toString()
                                    }
                                }
                            },
                            label = { Text("Start HH:mm") },
                            placeholder = { Text("14:00") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = endTime,
                            onValueChange = { raw ->
                                endTime = raw
                                validationError = null
                                val startClean = startTime.trim()
                                if (TimeBlockLifecycleEngine.isValidHHMM(startClean) && TimeBlockLifecycleEngine.isValidHHMM(raw)) {
                                    val sM = DateTimeUtils.parseTimeMinutes(startClean)
                                    val eM = DateTimeUtils.parseTimeMinutes(raw.trim())
                                    if (eM > sM) {
                                        durationStr = (eM - sM).coerceIn(5, 1440).toString()
                                    }
                                }
                            },
                            label = { Text("End HH:mm") },
                            placeholder = { Text("14:30") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (overlap.hasOverlap) {
                        Surface(
                            shape = RoundedCornerShape(style.smallCorner),
                            color = style.warnSoft,
                            border = BorderStroke(1.dp, style.warn.copy(alpha = 0.55f)),
                            tonalElevation = 0.dp
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(10.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(CairnIcons.AlertTriangle, contentDescription = null, tint = style.warn, modifier = Modifier.size(18.dp))
                                Text(overlap.conflictMessage, style = MaterialTheme.typography.bodySmall, color = style.text)
                            }
                        }
                    }
                }

                // Duration Presets & Exact Minutes Input
                Text("Duration spent (minutes)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = style.text)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(15, 30, 45, 60, 90).forEach { preset ->
                        CairnSelectChip(
                            label = "${preset}m",
                            selected = durationStr.trim() == preset.toString(),
                            onClick = {
                                durationStr = preset.toString()
                                validationError = null
                                if (timePrecision == "exact" && TimeBlockLifecycleEngine.isValidHHMM(startTime)) {
                                    endTime = DateTimeUtils.calculateEndTime(startTime.trim(), preset)
                                }
                            },
                            isEmberHighlight = true
                        )
                    }
                }
                OutlinedTextField(
                    value = durationStr,
                    onValueChange = {
                        durationStr = it.filter { ch -> ch.isDigit() }.take(4)
                        validationError = null
                    },
                    label = { Text("Minutes (5–1440)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )

                // Origin & Non-Destructive Linkage
                Text("Where this time came from", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = style.text)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        "unscheduled" to "Unscheduled",
                        "planned" to "Planned block",
                        "existing_task" to "Existing task"
                    ).forEach { (id, label) ->
                        CairnSelectChip(
                            label = label,
                            selected = origin == id,
                            onClick = {
                                origin = id
                                if (id == "unscheduled") {
                                    linkedBlockId = ""
                                    linkedTaskId = ""
                                } else if (id == "planned") {
                                    linkedTaskId = ""
                                } else {
                                    linkedBlockId = ""
                                }
                            }
                        )
                    }
                }

                if (origin == "planned") {
                    Text(
                        text = "Links for honest review only — original planned block timing stays untouched.",
                        style = MaterialTheme.typography.labelSmall,
                        color = style.text2
                    )
                    if (sameDayPlannedBlocks.isEmpty()) {
                        Text(
                            text = "No scheduled blocks on ${DateTimeUtils.getDayLabel(dateStr)}.",
                            style = MaterialTheme.typography.bodySmall,
                            color = style.text2
                        )
                    } else {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            sameDayPlannedBlocks.take(10).forEach { block ->
                                CairnSelectChip(
                                    label = "${block.scheduledTime} ${block.title}",
                                    selected = linkedBlockId == block.id,
                                    onClick = {
                                        linkedBlockId = block.id
                                        if (title.isBlank()) title = block.title
                                        if (category == "admin" && block.category.isNotBlank()) category = block.category
                                    }
                                )
                            }
                        }
                    }
                } else if (origin == "existing_task") {
                    if (existingTaskOptions.isEmpty()) {
                        Text(
                            text = "No backlog tasks or open practices found to link.",
                            style = MaterialTheme.typography.bodySmall,
                            color = style.text2
                        )
                    } else {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            existingTaskOptions.take(10).forEach { (id, label, catHint) ->
                                CairnSelectChip(
                                    label = label,
                                    selected = linkedTaskId == id,
                                    onClick = {
                                        linkedTaskId = id
                                        if (title.isBlank()) {
                                            title = label.substringAfter(": ").trim()
                                        }
                                        if (category == "admin" && catHint.isNotBlank()) {
                                            category = catHint
                                        }
                                    }
                                )
                            }
                        }
                    }
                }

                if (linkResolution.isOrphaned) {
                    Surface(
                        shape = RoundedCornerShape(style.smallCorner),
                        color = style.warnSoft,
                        border = BorderStroke(1.dp, style.warn.copy(alpha = 0.55f)),
                        tonalElevation = 0.dp
                    ) {
                        Text(
                            text = "Original item removed — past log history preserved.",
                            style = MaterialTheme.typography.labelSmall,
                            color = style.text,
                            modifier = Modifier.fillMaxWidth().padding(10.dp)
                        )
                    }
                }

                // Outcome & Partial Progress
                Text("Outcome", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = style.text)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        "completed" to "Completed",
                        "partly_done" to "Partly done",
                        "interrupted" to "Interrupted",
                        "overran" to "Overran",
                        "blocked" to "Blocked",
                        "replaced" to "Replaced",
                        "abandoned" to "Abandoned"
                    ).forEach { (id, label) ->
                        CairnSelectChip(
                            label = label,
                            selected = outcome == id,
                            onClick = {
                                outcome = id
                                if (id == "interrupted") interrupted = true
                            },
                            isEmberHighlight = true
                        )
                    }
                }

                if (outcome == "partly_done" || outcome == "interrupted") {
                    Text("Completion estimate (%)", style = MaterialTheme.typography.labelSmall, color = style.text2)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        listOf("25", "50", "75").forEach { pct ->
                            CairnSelectChip(
                                label = "${pct}%",
                                selected = partialPercentStr.trim() == pct,
                                onClick = { partialPercentStr = pct }
                            )
                        }
                        OutlinedTextField(
                            value = partialPercentStr,
                            onValueChange = { partialPercentStr = it.filter { ch -> ch.isDigit() }.take(3) },
                            label = { Text("0–100%") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                OutlinedTextField(
                    value = whatWasDone,
                    onValueChange = { whatWasDone = it },
                    label = { Text("What was actually done (optional)") },
                    placeholder = { Text("Concrete progress, milestone, or deliverable") },
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Interrupted or derailed?", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = style.text)
                    CairnSwitch(
                        checked = interrupted,
                        onCheckedChange = { interrupted = it },
                        contentDescriptionLabel = "Interrupted or derailed"
                    )
                }

                Text("Friction tags (optional)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = style.text)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    TimeBlockLifecycleEngine.DEFAULT_FRICTION_TAGS.forEach { (tagId, tagLabel) ->
                        val active = tagId in selectedFrictionTags
                        CairnSelectChip(
                            label = tagLabel,
                            selected = active,
                            onClick = {
                                val next = if (active) selectedFrictionTags - tagId else selectedFrictionTags + tagId
                                frictionTagsCsv = next.joinToString(",")
                            }
                        )
                    }
                }

                OutlinedTextField(
                    value = frictionReason,
                    onValueChange = { frictionReason = it },
                    label = { Text("What got in the way? (optional)") },
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = nextAdjustment,
                    onValueChange = { nextAdjustment = it },
                    label = { Text("Next adjustment (optional)") },
                    placeholder = { Text("e.g., Silence notifications before deep blocks") },
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Category", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = style.text)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    categories.filter { it.isArchived != true }.take(8).forEach { cat ->
                        CairnSelectChip(
                            label = "${cat.icon} ${cat.name}",
                            selected = category == cat.id,
                            onClick = { category = cat.id },
                            isEmberHighlight = true
                        )
                    }
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Additional notes (optional)") },
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Energy check-in before (optional, non-clinical)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = style.text)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("" to "Skip", "low" to "Low", "steady" to "Steady", "high" to "High", "prefer_not_to_say" to "Prefer not to say").forEach { (id, lbl) ->
                        CairnSelectChip(label = lbl, selected = energyBefore == id, onClick = { energyBefore = id })
                    }
                }
                Text("Energy check-in after (optional)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = style.text)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("" to "Skip", "low" to "Low", "steady" to "Steady", "high" to "High", "prefer_not_to_say" to "Prefer not to say").forEach { (id, lbl) ->
                        CairnSelectChip(label = lbl, selected = energyAfter == id, onClick = { energyAfter = id })
                    }
                }

                val historyEntries = initialNormalized?.editHistory.orEmpty()
                if (historyEntries.isNotEmpty()) {
                    HorizontalDivider(thickness = 1.dp, color = style.line)
                    Text(
                        text = "Edit history (${historyEntries.size})",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text
                    )
                    historyEntries.takeLast(5).reversed().forEach { entry ->
                        Text(
                            text = "${entry.editedAt.take(16).replace("T", " ")} · ${entry.summary}",
                            style = MaterialTheme.typography.labelSmall,
                            color = style.text2
                        )
                    }
                }

                if (validationError != null) {
                    Surface(
                        shape = RoundedCornerShape(style.smallCorner),
                        color = style.dangerSoft,
                        border = BorderStroke(1.dp, style.danger.copy(alpha = 0.55f)),
                        tonalElevation = 0.dp
                    ) {
                        Text(
                            text = validationError.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = style.danger,
                            modifier = Modifier.fillMaxWidth().padding(10.dp)
                        )
                    }
                }

                if (initialNormalized != null && onDelete != null) {
                    if (!confirmDelete) {
                        CairnSecondaryButton(
                            onClick = { confirmDelete = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(CairnIcons.Trash2, contentDescription = null, tint = style.danger, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Delete past log", color = style.danger)
                        }
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            CairnSecondaryButton(
                                onClick = { confirmDelete = false },
                                modifier = Modifier.weight(1f)
                            ) { Text("Keep") }
                            CairnPrimaryButton(
                                onClick = {
                                    onDelete(initialNormalized.id)
                                    onDismiss()
                                },
                                containerColor = style.danger,
                                contentColor = style.onPrimary,
                                modifier = Modifier.weight(1f)
                            ) { Text("Confirm Delete") }
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    CairnSecondaryButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f)
                    ) { Text("Cancel") }
                    CairnPrimaryButton(
                        onClick = {
                            val draft = TimeBlockLifecycleEngine.PastTimeLogDraft(
                                existingLogId = initialNormalized?.id,
                                date = dateStr,
                                title = title.trim(),
                                category = category,
                                timePrecision = timePrecision,
                                startTime = if (timePrecision == "exact") startTime.trim() else "",
                                endTime = if (timePrecision == "exact") endTime.trim() else "",
                                timePeriod = if (timePrecision == "approximate") timePeriod else "anytime",
                                durationMinutes = durationStr.trim().toIntOrNull() ?: 0,
                                origin = origin,
                                linkedBlockId = if (origin == "planned") linkedBlockId.ifBlank { null } else null,
                                linkedTaskId = if (origin == "existing_task") linkedTaskId.ifBlank { null } else null,
                                whatWasDone = whatWasDone.trim().ifBlank { null },
                                outcome = outcome,
                                partialCompletionPercent = if (outcome == "partly_done" || outcome == "interrupted") {
                                    partialPercentStr.trim().toIntOrNull()
                                } else {
                                    null
                                },
                                interrupted = interrupted,
                                frictionTags = selectedFrictionTags.toList(),
                                frictionReason = frictionReason.trim().ifBlank { null },
                                nextAdjustment = nextAdjustment.trim().ifBlank { null },
                                notes = notes.trim().ifBlank { null },
                                energyBefore = energyBefore.ifBlank { null },
                                energyAfter = energyAfter.ifBlank { null }
                            )
                            val err = TimeBlockLifecycleEngine.validatePastTimeLogDraft(draft)
                            if (err != null) {
                                validationError = err
                            } else {
                                if (onSaveDraft != null) {
                                    onSaveDraft(draft)
                                } else {
                                    onSave(
                                        draft.startTime,
                                        draft.endTime,
                                        draft.title,
                                        draft.category,
                                        draft.notes
                                    )
                                }
                                onDismiss()
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text(if (isEditing) "Update Log" else "Save Log") }
                }
            }
        }
    }
}

@Composable
fun DailyShutdownRitualDialog(
    dateStr: String,
    tasks: List<TimeBlockTask>,
    onDismiss: () -> Unit,
    onConfirmShutdown: (rolloverToTomorrow: Boolean) -> Unit
) {
    val style = LocalSanctuaryStyle.current
    var rollover by remember { mutableStateOf(true) }
    val tomorrow = remember(dateStr) { DateTimeUtils.addDays(dateStr, 1) }
    val preview = remember(tasks, dateStr, rollover) {
        TimeBlockingEngine.prepareDailyShutdownRollover(tasks, dateStr, rollover, tomorrow)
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
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(CairnIcons.Moon, contentDescription = null, tint = style.emberText, modifier = Modifier.size(20.dp))
                    Text("Daily Shutdown Ritual", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, color = style.text)
                }
                CairnSunkenBox(borderColor = style.ember.copy(alpha = 0.35f)) {
                    Text(
                        "Focus Execution Score: ${preview.focusScorePercent}%",
                        fontWeight = FontWeight.SemiBold,
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = CairnMonoFamily),
                        color = style.emberText
                    )
                    Text("Completed today: ${preview.completedCount} timeline blocks", style = MaterialTheme.typography.bodySmall, color = style.text2)
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .toggleable(
                            value = rollover,
                            role = Role.Checkbox,
                            onValueChange = { rollover = it }
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Checkbox(
                        checked = rollover,
                        onCheckedChange = null,
                        colors = CheckboxDefaults.colors(
                            checkedColor = style.primary,
                            checkmarkColor = style.onPrimary,
                            uncheckedColor = style.lineStrong
                        )
                    )
                    Text(
                        "Roll unfinished blocks into tomorrow's unscheduled pool ($tomorrow)",
                        style = MaterialTheme.typography.bodySmall,
                        color = style.text
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    CairnSecondaryButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Cancel") }
                    CairnPrimaryButton(
                        onClick = {
                            onConfirmShutdown(rollover)
                            onDismiss()
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("Complete Shutdown") }
                }
            }
        }
    }
}
