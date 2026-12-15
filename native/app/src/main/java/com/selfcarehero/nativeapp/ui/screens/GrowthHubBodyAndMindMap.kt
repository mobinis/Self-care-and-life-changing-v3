package com.selfcarehero.nativeapp.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.ExerciseItem
import com.selfcarehero.nativeapp.domain.WeeklyStimulusZone
import com.selfcarehero.nativeapp.domain.WorkoutExerciseLog
import com.selfcarehero.nativeapp.domain.WorkoutRoutineExercise
import com.selfcarehero.nativeapp.domain.WorkoutRoutineTemplate
import com.selfcarehero.nativeapp.domain.WorkoutScienceEngine
import com.selfcarehero.nativeapp.domain.WorkoutSessionRecord
import com.selfcarehero.nativeapp.domain.WorkoutSet
import com.selfcarehero.nativeapp.ui.SanctuaryViewModel
import com.selfcarehero.nativeapp.ui.components.CairnIcons
import com.selfcarehero.nativeapp.ui.components.CairnPrimaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSecondaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSegmentBar
import com.selfcarehero.nativeapp.ui.components.CairnSelectChip
import com.selfcarehero.nativeapp.ui.components.CairnSlider
import com.selfcarehero.nativeapp.ui.components.CairnSunkenBox
import com.selfcarehero.nativeapp.ui.components.CairnTagBadge
import com.selfcarehero.nativeapp.ui.theme.CairnMonoFamily
import com.selfcarehero.nativeapp.ui.theme.CairnSectionKicker
import com.selfcarehero.nativeapp.ui.theme.CairnStatusWarn
import com.selfcarehero.nativeapp.ui.theme.InkEmberDarkWarn
import com.selfcarehero.nativeapp.ui.theme.LocalSanctuaryStyle
import kotlinx.coroutines.delay
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CalisthenicsWorkoutHubSection(
    appState: AppState,
    viewModel: SanctuaryViewModel
) {
    val style = LocalSanctuaryStyle.current
    var workoutTab by rememberSaveable { mutableStateOf("heatmap") } // heatmap | split | routines | exercises | history
    var patternFilter by rememberSaveable { mutableStateOf("all") }
    var exerciseQuery by remember { mutableStateOf("") }
    var activeTemplateForPlayer by remember { mutableStateOf<WorkoutRoutineTemplate?>(null) }
    var showPlayer by remember { mutableStateOf(false) }
    var showCustomExerciseDialog by remember { mutableStateOf(false) }
    var showTemplateDialog by remember { mutableStateOf(false) }

    val defaultSplit = remember {
        listOf(
            "Mon" to "push",
            "Tue" to "pull",
            "Wed" to "core",
            "Thu" to "push",
            "Fri" to "pull",
            "Sat" to "legs",
            "Sun" to "mobility"
        )
    }
    val savedSplitStr = appState.userSettings?.get("workoutSplit")?.jsonPrimitive?.contentOrNull
    val weeklySplit = remember(savedSplitStr) {
        val parsed = savedSplitStr
            ?.split(",")
            ?.mapNotNull { entry ->
                val parts = entry.split(":")
                if (parts.size == 2) parts[0].trim() to parts[1].trim() else null
            }
            ?.toMap()
            .orEmpty()
        mutableStateListOf<Pair<String, String>>().apply {
            defaultSplit.forEach { (day, fallback) ->
                add(day to (parsed[day] ?: fallback))
            }
        }
    }

    val totalSessions = appState.workoutSessions.size
    val totalReps = appState.workoutSessions.sumOf { it.totalVolumeReps }
    val totalMinutes = appState.workoutSessions.sumOf { it.durationMinutes }

    val patternVolumes = remember(appState.workoutSessions) {
        val patterns = listOf("push", "pull", "legs", "core", "cardio", "mobility")
        patterns.associateWith { pat ->
            appState.workoutSessions.sumOf { sess ->
                sess.exercises.filter { it.pattern == pat }.sumOf { ex ->
                    ex.sets.filter { it.isCompleted }.sumOf { it.reps }
                }
            }
        }
    }

    SanctuarySectionCard(
        title = "BODYWEIGHT WORKOUTS & STRENGTH",
        actionLabel = "Quick Start",
        onAction = { activeTemplateForPlayer = null; showPlayer = true }
    ) {
        Text(
            "$totalSessions sessions • $totalReps total reps • ${totalMinutes}m logged",
            style = MaterialTheme.typography.labelSmall,
            fontFamily = CairnMonoFamily,
            color = style.text2
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            CairnPrimaryButton(
                onClick = {
                    activeTemplateForPlayer = null
                    showPlayer = true
                },
                modifier = Modifier.weight(1f)
            ) {
                Icon(CairnIcons.Play, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Quick Workout", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            CairnSecondaryButton(
                onClick = { showTemplateDialog = true },
                modifier = Modifier.weight(1f)
            ) {
                Icon(CairnIcons.Plus, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("New Routine", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(
                "heatmap" to "Muscle Map",
                "split" to "Weekly Split",
                "routines" to "Routines (${appState.workoutTemplates.size})",
                "exercises" to "Exercises (${appState.exerciseLibrary.size})",
                "history" to "History ($totalSessions)"
            ).forEach { (id, label) ->
                val active = workoutTab == id
                CairnSelectChip(
                    label = label,
                    selected = active,
                    onClick = { workoutTab = id },
                    isEmberHighlight = true,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .semantics {
                            role = Role.Tab
                            selected = active
                        }
                )
            }
        }

        val balanceReport = remember(appState.workoutSessions) {
            WorkoutScienceEngine.evaluateWeeklyMuscleBalance(appState.workoutSessions)
        }

        when (workoutTab) {
            "heatmap" -> {
                InteractiveCalisthenicsBodyMapSection(
                    sessions = appState.workoutSessions,
                    balanceReport = balanceReport,
                    onFilterRoutineByPattern = { pat ->
                        patternFilter = pat
                        workoutTab = "exercises"
                    }
                )
                Text("WEEKLY MUSCLE TRAINING BALANCE", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = style.text2)
                val primaryColor = style.ember
                val passColor = style.ok
                val warnColor = if (style.isDark) InkEmberDarkWarn else CairnStatusWarn
                val trackColor = style.lineStrong
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    balanceReport.groups.forEach { g ->
                        val ratio = (g.weeklySets.toFloat() / 20f).coerceIn(0f, 1f)
                        val barColor = when (g.stimulusZone) {
                            WeeklyStimulusZone.OPTIMAL_10_20 -> passColor
                            WeeklyStimulusZone.HIGH_20_PLUS -> warnColor
                            else -> primaryColor
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(g.label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = style.text)
                                Text(
                                    "${g.weeklySets} sets • ${g.zoneLabel}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = CairnMonoFamily,
                                    color = style.text2
                                )
                            }
                            Canvas(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .semantics {
                                        contentDescription = "${g.label}: ${g.weeklySets} weekly sets, ${g.zoneLabel}"
                                    }
                            ) {
                                drawRoundRect(color = trackColor, size = size)
                                if (ratio > 0f) {
                                    drawRoundRect(color = barColor, size = size.copy(width = size.width * ratio))
                                }
                            }
                        }
                    }
                }
                Text("ALL-TIME PATTERN REPS", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = style.text2)
                val maxReps = max(1, patternVolumes.values.maxOrNull() ?: 1)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    patternVolumes.forEach { (pat, reps) ->
                        val ratio = (reps.toFloat() / maxReps).coerceIn(0f, 1f)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                pat.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = style.text,
                                modifier = Modifier.width(68.dp)
                            )
                            Canvas(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(10.dp)
                                    .semantics { contentDescription = "${pat.uppercase()}: $reps reps" }
                            ) {
                                drawRoundRect(color = trackColor, size = size)
                                if (ratio > 0f) {
                                    drawRoundRect(
                                        color = primaryColor,
                                        size = size.copy(width = size.width * ratio)
                                    )
                                }
                            }
                            Text(
                                "$reps reps",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = CairnMonoFamily,
                                color = style.text2,
                                modifier = Modifier.width(60.dp)
                            )
                        }
                    }
                }
            }
            "split" -> {
                val options = listOf("push", "pull", "legs", "core", "cardio", "mobility", "rest")
                weeklySplit.forEachIndexed { idx, (day, currentPat) ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(day, fontWeight = FontWeight.SemiBold, color = style.text, modifier = Modifier.width(42.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                            options.forEach { opt ->
                                CairnSelectChip(
                                    label = opt,
                                    selected = currentPat == opt,
                                    onClick = {
                                        weeklySplit[idx] = day to opt
                                        viewModel.saveWorkoutWeeklySplit(weeklySplit.toMap())
                                    },
                                    isEmberHighlight = true
                                )
                            }
                        }
                    }
                }
            }
            "routines" -> {
                if (appState.workoutTemplates.isEmpty()) {
                    Text("No saved workout templates yet.", style = MaterialTheme.typography.bodySmall, color = style.text2)
                }
                appState.workoutTemplates.forEach { tpl ->
                    CairnSunkenBox {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text("${tpl.icon} ${tpl.name}", fontWeight = FontWeight.SemiBold, color = style.text)
                                Text(
                                    "${tpl.exercises.size} exercises • ~${tpl.estimatedMinutes}m",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = CairnMonoFamily,
                                    color = style.text2
                                )
                            }
                            CairnPrimaryButton(
                                onClick = { activeTemplateForPlayer = tpl; showPlayer = true },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                            ) { Text("Start", fontSize = 11.sp) }
                            if (tpl.isCustom == true) {
                                IconButton(
                                    onClick = { viewModel.deleteWorkoutTemplate(tpl.id) },
                                    modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                ) {
                                    Icon(CairnIcons.Trash2, contentDescription = "Delete Routine", tint = style.danger, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
            "exercises" -> {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = exerciseQuery,
                        onValueChange = { exerciseQuery = it },
                        label = { Text("Search exercise or muscle") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    CairnSecondaryButton(onClick = { showCustomExerciseDialog = true }) {
                        Text("+ Custom")
                    }
                }
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("all", "push", "pull", "legs", "core", "cardio", "mobility").forEach { pat ->
                        CairnSelectChip(
                            label = pat.uppercase(),
                            selected = patternFilter == pat,
                            onClick = { patternFilter = pat },
                            isEmberHighlight = true
                        )
                    }
                }
                val filtered = appState.exerciseLibrary.filter { ex ->
                    (patternFilter == "all" || ex.pattern == patternFilter) &&
                        (exerciseQuery.isBlank() || ex.name.contains(exerciseQuery, true) || ex.primaryMuscle.contains(exerciseQuery, true))
                }
                if (filtered.isEmpty()) {
                    Text(
                        "No exercises match \"$exerciseQuery\" under ${patternFilter.uppercase()}.",
                        style = MaterialTheme.typography.bodySmall,
                        color = style.text2
                    )
                }
                filtered.take(25).forEach { ex ->
                    CairnSunkenBox {
                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text("${ex.icon} ${ex.name}", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodySmall, color = style.text)
                            CairnTagBadge(text = "${ex.pattern.uppercase()} • ${ex.defaultSets}x${ex.defaultReps}", isEmber = true)
                        }
                        Text("Primary: ${ex.primaryMuscle} (${ex.equipment})", style = MaterialTheme.typography.labelSmall, color = style.text2)
                        if (ex.formCues.isNotEmpty()) {
                            Text("Cue: ${ex.formCues.first()}", style = MaterialTheme.typography.labelSmall, color = style.text)
                        }
                    }
                }
            }
            "history" -> {
                if (appState.workoutSessions.isEmpty()) {
                    Text("Complete a workout to see your session logs & personal bests.", style = MaterialTheme.typography.bodySmall, color = style.text2)
                }
                appState.workoutSessions.take(15).forEach { sess ->
                    CairnSunkenBox {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(CairnIcons.Dumbbell, contentDescription = null, tint = style.emberText, modifier = Modifier.size(16.dp))
                                    Text(sess.routineName, fontWeight = FontWeight.SemiBold, color = style.text)
                                }
                                Text(
                                    "${sess.date} • ${sess.durationMinutes}m • ${sess.totalVolumeReps} reps",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = CairnMonoFamily,
                                    color = style.text2
                                )
                            }
                            CairnTagBadge(text = "+${sess.xpEarned} XP", isEmber = true)
                        }
                    }
                }
            }
        }
    }

    if (showPlayer) {
        WorkoutPlayerDialog(
            template = activeTemplateForPlayer,
            exerciseLibrary = appState.exerciseLibrary,
            prepDefault = appState.workoutTimerConfig?.preparationSeconds ?: 10,
            restDefault = appState.workoutTimerConfig?.restSeconds ?: 45,
            onDismiss = { showPlayer = false },
            onSaveSession = { name, mins, logs, notes, overallRpe ->
                viewModel.saveWorkoutSession(name, mins, logs, notes, overallRpe)
                showPlayer = false
            }
        )
    }

    if (showCustomExerciseDialog) {
        CustomExerciseDialog(
            onDismiss = { showCustomExerciseDialog = false },
            onSave = { name, pat, muscle, eq, sets, reps ->
                viewModel.addCustomExercise(name, pat, muscle, eq, sets, reps)
            }
        )
    }

    if (showTemplateDialog) {
        WorkoutTemplateDialog(
            exercises = appState.exerciseLibrary,
            onDismiss = { showTemplateDialog = false },
            onSave = { name, desc, mins, picked ->
                viewModel.addWorkoutTemplate(name, desc, mins, picked)
            }
        )
    }
}

@Composable
fun WorkoutPlayerDialog(
    template: WorkoutRoutineTemplate?,
    exerciseLibrary: List<ExerciseItem>,
    prepDefault: Int,
    restDefault: Int,
    onDismiss: () -> Unit,
    onSaveSession: (routineName: String, durationMinutes: Int, exercises: List<WorkoutExerciseLog>, notes: String?, overallRpe: Double?) -> Unit
) {
    val style = LocalSanctuaryStyle.current
    val haptic = LocalHapticFeedback.current
    var routineName by remember { mutableStateOf(template?.name ?: "Calisthenics Strength Session") }
    var phase by remember { mutableStateOf("prep") }
    var timerRunning by remember { mutableStateOf(false) }
    var remainingSeconds by remember { mutableIntStateOf(prepDefault.coerceIn(3, 60)) }
    var elapsedTotalSeconds by remember { mutableIntStateOf(0) }
    var overallRpe by remember { mutableFloatStateOf(7.5f) }
    var notes by remember { mutableStateOf("") }

    val exerciseLogs = remember {
        mutableStateListOf<WorkoutExerciseLog>().apply {
            val seed = if (template != null && template.exercises.isNotEmpty()) {
                template.exercises.map { tex ->
                    val ex = exerciseLibrary.firstOrNull { it.id == tex.exerciseId }
                    WorkoutExerciseLog(
                        exerciseId = tex.exerciseId,
                        exerciseName = ex?.name ?: tex.exerciseId,
                        pattern = ex?.pattern ?: "push",
                        icon = ex?.icon ?: "💪",
                        sets = (1..tex.sets).map { s -> WorkoutSet(s, tex.targetReps, ex?.defaultWeightKg ?: 0.0, false) }
                    )
                }
            } else {
                exerciseLibrary.take(3).map { ex ->
                    WorkoutExerciseLog(
                        exerciseId = ex.id,
                        exerciseName = ex.name,
                        pattern = ex.pattern,
                        icon = ex.icon,
                        sets = (1..ex.defaultSets).map { s -> WorkoutSet(s, ex.defaultReps, ex.defaultWeightKg ?: 0.0, false) }
                    )
                }
            }
            addAll(seed)
        }
    }

    LaunchedEffect(timerRunning, phase) {
        while (timerRunning && phase != "complete") {
            delay(1000L)
            elapsedTotalSeconds++
            if (remainingSeconds > 1) {
                remainingSeconds--
            } else {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                when (phase) {
                    "prep" -> {
                        phase = "work"
                        remainingSeconds = 45
                    }
                    "work" -> {
                        phase = "rest"
                        remainingSeconds = restDefault.coerceIn(10, 180)
                    }
                    "rest" -> {
                        phase = "work"
                        remainingSeconds = 45
                    }
                }
            }
        }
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
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "Live Interval Workout Player",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text,
                    modifier = Modifier.semantics { heading() }
                )
                OutlinedTextField(value = routineName, onValueChange = { routineName = it }, label = { Text("Session Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())

                Surface(
                    shape = RoundedCornerShape(style.controlCorner),
                    color = style.emberSoft,
                    border = BorderStroke(1.dp, style.ember.copy(alpha = 0.45f)),
                    tonalElevation = 0.dp
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                "PHASE: ${phase.uppercase()}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = style.emberText
                            )
                            Text(
                                "${remainingSeconds}s",
                                fontSize = 28.sp,
                                fontFamily = CairnMonoFamily,
                                fontWeight = FontWeight.Bold,
                                color = style.text
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            CairnPrimaryButton(onClick = { timerRunning = !timerRunning }) {
                                Icon(if (timerRunning) CairnIcons.Pause else CairnIcons.Play, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(if (timerRunning) "Pause" else "Pacer")
                            }
                            CairnSecondaryButton(
                                onClick = {
                                    phase = when (phase) {
                                        "prep" -> "work"
                                        "work" -> "rest"
                                        else -> "work"
                                    }
                                    remainingSeconds = if (phase == "rest") restDefault else 45
                                }
                            ) { Text("Skip") }
                        }
                    }
                }

                exerciseLogs.forEachIndexed { exIdx, log ->
                    CairnSunkenBox {
                        Text("${log.icon} ${log.exerciseName}", fontWeight = FontWeight.SemiBold, color = style.text)
                        log.sets.forEachIndexed { setIdx, st ->
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                Checkbox(
                                    checked = st.isCompleted,
                                    onCheckedChange = { checked ->
                                        val updatedSets = log.sets.toMutableList()
                                        updatedSets[setIdx] = st.copy(isCompleted = checked)
                                        exerciseLogs[exIdx] = log.copy(sets = updatedSets)
                                    },
                                    colors = CheckboxDefaults.colors(
                                        checkedColor = style.primary,
                                        checkmarkColor = style.onPrimary,
                                        uncheckedColor = style.text2
                                    )
                                )
                                Text("Set ${st.setNumber}", style = MaterialTheme.typography.labelSmall, fontFamily = CairnMonoFamily, color = style.text2, modifier = Modifier.width(44.dp))
                                CairnSecondaryButton(
                                    onClick = {
                                        val updatedSets = log.sets.toMutableList()
                                        updatedSets[setIdx] = st.copy(reps = max(1, st.reps - 1))
                                        exerciseLogs[exIdx] = log.copy(sets = updatedSets)
                                    },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                ) { Text("-", modifier = Modifier.semantics { contentDescription = "Decrease reps for ${log.exerciseName} set ${st.setNumber}" }) }
                                Text("${st.reps}r", fontWeight = FontWeight.Bold, fontFamily = CairnMonoFamily, style = MaterialTheme.typography.bodySmall, color = style.text)
                                CairnSecondaryButton(
                                    onClick = {
                                        val updatedSets = log.sets.toMutableList()
                                        updatedSets[setIdx] = st.copy(reps = st.reps + 1)
                                        exerciseLogs[exIdx] = log.copy(sets = updatedSets)
                                    },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                ) { Text("+", modifier = Modifier.semantics { contentDescription = "Increase reps for ${log.exerciseName} set ${st.setNumber}" }) }
                            }
                        }
                    }
                }

                val rpeStep = ((overallRpe * 2f).roundToInt() / 2.0).coerceIn(5.0, 10.0)
                val rpeGuide = WorkoutScienceEngine.getRpeAutoregulationGuidance(rpeStep)
                CairnSunkenBox {
                    Text(
                        "Session Effort: RPE $rpeStep (${rpeGuide.rirLabel})",
                        style = MaterialTheme.typography.labelMedium,
                        fontFamily = CairnMonoFamily,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text
                    )
                    CairnSlider(
                        value = overallRpe,
                        onValueChange = { overallRpe = it },
                        valueRange = 5f..10f,
                        steps = 9
                    )
                    Text(rpeGuide.guidance, style = MaterialTheme.typography.labelSmall, color = style.text2)
                }

                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Workout Notes / PR feeling") }, modifier = Modifier.fillMaxWidth())

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    CairnSecondaryButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Cancel") }
                    CairnPrimaryButton(
                        onClick = {
                            phase = "complete"
                            val mins = max(5, elapsedTotalSeconds / 60)
                            onSaveSession(routineName, mins, exerciseLogs.toList(), notes.takeIf { it.isNotBlank() }, rpeStep)
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("Finish & Save") }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CustomExerciseDialog(
    onDismiss: () -> Unit,
    onSave: (name: String, pattern: String, primaryMuscle: String, equipment: String, sets: Int, reps: Int) -> Unit
) {
    val style = LocalSanctuaryStyle.current
    var name by rememberSaveable { mutableStateOf("") }
    var nameError by remember { mutableStateOf<String?>(null) }
    var pattern by rememberSaveable { mutableStateOf("push") }
    var muscle by rememberSaveable { mutableStateOf("Chest & Triceps") }
    var equipment by rememberSaveable { mutableStateOf("Bodyweight") }
    var setsStr by rememberSaveable { mutableStateOf("3") }
    var repsStr by rememberSaveable { mutableStateOf("10") }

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
                Text(
                    "Add Custom Exercise",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text,
                    modifier = Modifier.semantics { heading() }
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        if (nameError != null && it.isNotBlank()) nameError = null
                    },
                    label = { Text("Exercise Name") },
                    isError = nameError != null,
                    supportingText = nameError?.let { err -> { Text(err) } },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("push", "pull", "legs", "core", "cardio", "mobility").forEach { pat ->
                        CairnSelectChip(
                            label = pat.uppercase(),
                            selected = pattern == pat,
                            onClick = { pattern = pat },
                            isEmberHighlight = true
                        )
                    }
                }
                OutlinedTextField(value = muscle, onValueChange = { muscle = it }, label = { Text("Primary Muscle") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = equipment, onValueChange = { equipment = it }, label = { Text("Equipment") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = setsStr, onValueChange = { setsStr = it.filter(Char::isDigit) }, label = { Text("Sets") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = repsStr, onValueChange = { repsStr = it.filter(Char::isDigit) }, label = { Text("Reps") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    CairnSecondaryButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Cancel") }
                    CairnPrimaryButton(
                        onClick = {
                            if (name.isBlank()) {
                                nameError = "Enter an exercise name."
                            } else {
                                onSave(name, pattern, muscle, equipment, setsStr.toIntOrNull() ?: 3, repsStr.toIntOrNull() ?: 10)
                                onDismiss()
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("Save") }
                }
            }
        }
    }
}

@Composable
fun WorkoutTemplateDialog(
    exercises: List<ExerciseItem>,
    onDismiss: () -> Unit,
    onSave: (name: String, description: String, estimatedMinutes: Int, items: List<WorkoutRoutineExercise>) -> Unit
) {
    val style = LocalSanctuaryStyle.current
    var name by rememberSaveable { mutableStateOf("") }
    var desc by rememberSaveable { mutableStateOf("") }
    var minsStr by rememberSaveable { mutableStateOf("30") }
    var formError by remember { mutableStateOf<String?>(null) }
    val selectedIds = remember { mutableStateListOf<String>() }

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
                    "Create Workout Routine",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text,
                    modifier = Modifier.semantics { heading() }
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        if (formError != null && it.isNotBlank()) formError = null
                    },
                    label = { Text("Routine Name") },
                    isError = formError != null && name.isBlank(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = minsStr, onValueChange = { minsStr = it.filter(Char::isDigit) }, label = { Text("Estimated Minutes") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Text("Select Exercises", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = style.text)
                exercises.take(15).forEach { ex ->
                    val checked = ex.id in selectedIds
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clickable {
                                if (checked) selectedIds.remove(ex.id) else selectedIds.add(ex.id)
                                if (formError != null && selectedIds.isNotEmpty() && name.isNotBlank()) formError = null
                            }
                    ) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = {
                                if (it) selectedIds.add(ex.id) else selectedIds.remove(ex.id)
                                if (formError != null && selectedIds.isNotEmpty() && name.isNotBlank()) formError = null
                            },
                            colors = CheckboxDefaults.colors(
                                checkedColor = style.primary,
                                checkmarkColor = style.onPrimary,
                                uncheckedColor = style.text2
                            )
                        )
                        Text("${ex.icon} ${ex.name} (${ex.pattern})", style = MaterialTheme.typography.bodySmall, color = style.text)
                    }
                }
                formError?.let { err ->
                    Text(err, style = MaterialTheme.typography.labelSmall, color = style.danger)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    CairnSecondaryButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Cancel") }
                    CairnPrimaryButton(
                        onClick = {
                            when {
                                name.isBlank() -> formError = "Enter a routine name."
                                selectedIds.isEmpty() -> formError = "Select at least one exercise."
                                else -> {
                                    val mapped = selectedIds.map { id ->
                                        val ex = exercises.firstOrNull { it.id == id }
                                        WorkoutRoutineExercise(
                                            exerciseId = id,
                                            sets = ex?.defaultSets ?: 3,
                                            targetReps = ex?.defaultReps ?: 10
                                        )
                                    }
                                    onSave(name, desc, minsStr.toIntOrNull() ?: 30, mapped)
                                    onDismiss()
                                }
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("Create") }
                }
            }
        }
    }
}

private enum class BodyMapViewOrientation(val label: String) {
    FRONT("Front"),
    BACK("Back"),
    BOTH("Both")
}

private enum class MuscleGroupKey(
    val key: String,
    val displayName: String,
    val pattern: String,
    val desc: String,
    val targets: String
) {
    CHEST(
        key = "chest",
        displayName = "Pectoralis Major & Minor",
        pattern = "push",
        desc = "Clavicular & sternal chest plates for pressing and dips.",
        targets = "Standard Push-ups, Dips, Ring Flies"
    ),
    SHOULDERS(
        key = "shoulders",
        displayName = "Anterior & Lateral Deltoids",
        pattern = "push",
        desc = "Overhead pressing and scapular stabilization.",
        targets = "Pike Push-ups, Handstand Holds, Planche Leans"
    ),
    BICEPS(
        key = "biceps",
        displayName = "Biceps Brachii & Brachialis",
        pattern = "pull",
        desc = "Elbow flexors and forearm supination drivers for vertical pulling.",
        targets = "Chin-ups, Commando Pull-ups, Inverted Rows"
    ),
    TRICEPS(
        key = "triceps",
        displayName = "Triceps (3 Heads)",
        pattern = "push",
        desc = "Lateral, long, and medial heads for lockouts and dips.",
        targets = "Diamond Push-ups, Dips, Tiger Bend Push-ups"
    ),
    ABS(
        key = "abs",
        displayName = "Rectus Abdominis & Obliques",
        pattern = "core",
        desc = "Anterior core bracing and anti-extension trunk stability.",
        targets = "Hanging Leg Raises, Hollow Body, L-Sit"
    ),
    LATS(
        key = "lats",
        displayName = "Latissimus Dorsi",
        pattern = "pull",
        desc = "Primary vertical and horizontal pulling musculature.",
        targets = "Wide-Grip Pull-ups, Archer Pull-ups, Front Lever"
    ),
    BACK(
        key = "back",
        displayName = "Trapezius & Rhomboids",
        pattern = "pull",
        desc = "Upper and mid-back scaffolding for posture and scapular retraction.",
        targets = "Face Pulls, Australian Rows, Scapular Pulls"
    ),
    GLUTES(
        key = "glutes",
        displayName = "Gluteus Maximus & Medius",
        pattern = "legs",
        desc = "Posterior chain hip extension and pelvic stability.",
        targets = "Deep Squats, Bulgarian Split Squats, Glute Bridges"
    ),
    QUADS(
        key = "quads",
        displayName = "Quadriceps",
        pattern = "legs",
        desc = "Knee extensors driving squat mechanics and deceleration.",
        targets = "Pistol Squats, Sissy Squats, Step-ups"
    ),
    HAMSTRINGS(
        key = "hamstrings",
        displayName = "Hamstrings Complex",
        pattern = "legs",
        desc = "Posterior knee flexion and hip hinge control.",
        targets = "Nordic Curls, Single-Leg Romanian Deadlifts"
    ),
    CALVES(
        key = "calves",
        displayName = "Gastrocnemius & Soleus",
        pattern = "legs",
        desc = "Ankle plantarflexion and elastic gait stability.",
        targets = "Single-Leg Calf Raises, Jump Rope, Box Hops"
    )
}

private data class MuscleVolumeSummary(
    val sets: Int = 0,
    val exercises: List<String> = emptyList()
)

private fun compute7DayMuscleVolume(
    sessions: List<WorkoutSessionRecord>,
    nowMs: Long = System.currentTimeMillis()
): Map<MuscleGroupKey, MuscleVolumeSummary> {
    val oneWeekAgo = nowMs - 7L * 24L * 60L * 60L * 1000L
    val recent = sessions.filter { it.timestamp >= oneWeekAgo }
    val setsMap = MuscleGroupKey.entries.associateWith { 0 }.toMutableMap()
    val exMap = MuscleGroupKey.entries.associateWith { linkedSetOf<String>() }.toMutableMap()

    fun addVolume(muscle: MuscleGroupKey, deltaSets: Int, exName: String) {
        setsMap[muscle] = (setsMap[muscle] ?: 0) + deltaSets
        exMap[muscle]?.add(exName)
    }

    recent.forEach { session ->
        session.exercises.forEach { exLog ->
            val completedSets = exLog.sets.count { it.isCompleted }
            if (completedSets <= 0) return@forEach
            val lower = exLog.exerciseName.lowercase()
            val pat = exLog.pattern.lowercase()
            when {
                pat == "push" || "push" in lower || "dip" in lower || "press" in lower || "chest" in lower -> {
                    addVolume(MuscleGroupKey.CHEST, completedSets, exLog.exerciseName)
                    addVolume(MuscleGroupKey.SHOULDERS, ceil(completedSets * 0.7).toInt(), exLog.exerciseName)
                    addVolume(MuscleGroupKey.TRICEPS, ceil(completedSets * 0.8).toInt(), exLog.exerciseName)
                }
                pat == "pull" || "pull" in lower || "chin" in lower || "row" in lower -> {
                    addVolume(MuscleGroupKey.LATS, completedSets, exLog.exerciseName)
                    addVolume(MuscleGroupKey.BACK, ceil(completedSets * 0.8).toInt(), exLog.exerciseName)
                    addVolume(MuscleGroupKey.BICEPS, ceil(completedSets * 0.7).toInt(), exLog.exerciseName)
                }
                pat == "legs" || "squat" in lower || "lunge" in lower || "jump" in lower -> {
                    addVolume(MuscleGroupKey.QUADS, completedSets, exLog.exerciseName)
                    addVolume(MuscleGroupKey.GLUTES, ceil(completedSets * 0.8).toInt(), exLog.exerciseName)
                    addVolume(MuscleGroupKey.HAMSTRINGS, ceil(completedSets * 0.7).toInt(), exLog.exerciseName)
                    addVolume(MuscleGroupKey.CALVES, ceil(completedSets * 0.5).toInt(), exLog.exerciseName)
                }
                pat == "core" || "plank" in lower || "hollow" in lower || "crunch" in lower || "leg raise" in lower -> {
                    addVolume(MuscleGroupKey.ABS, completedSets, exLog.exerciseName)
                }
                else -> {
                    addVolume(MuscleGroupKey.ABS, ceil(completedSets * 0.5).toInt(), exLog.exerciseName)
                }
            }
        }
    }

    return MuscleGroupKey.entries.associateWith { m ->
        MuscleVolumeSummary(
            sets = setsMap[m] ?: 0,
            exercises = exMap[m]?.toList().orEmpty()
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun InteractiveCalisthenicsBodyMapSection(
    sessions: List<WorkoutSessionRecord>,
    balanceReport: com.selfcarehero.nativeapp.domain.WeeklyMuscleBalanceReport,
    onFilterRoutineByPattern: (String) -> Unit
) {
    val style = LocalSanctuaryStyle.current
    val haptic = LocalHapticFeedback.current
    var orientation by rememberSaveable { mutableStateOf(BodyMapViewOrientation.BOTH) }
    var selectedMuscle by rememberSaveable { mutableStateOf<MuscleGroupKey?>(MuscleGroupKey.CHEST) }

    val volumeMap = remember(sessions) { compute7DayMuscleVolume(sessions) }

    fun toggleMuscle(target: MuscleGroupKey) {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        selectedMuscle = if (selectedMuscle == target) null else target
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Header + Orientation Switcher matching BodyMuscleHeatmap.tsx
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(style.controlCorner))
                        .background(style.surfaceSunken)
                        .border(1.dp, style.line, RoundedCornerShape(style.controlCorner)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = CairnIcons.Activity,
                        contentDescription = null,
                        tint = style.emberText,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Muscle Stimulus Map",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = style.text
                        )
                        CairnTagBadge(text = "7-Day Volume")
                    }
                    Text(
                        text = "Tracks how many hard sets each muscle group got over the last 7 days",
                        style = MaterialTheme.typography.labelSmall,
                        color = style.text2
                    )
                }
            }
        }

        CairnSegmentBar(
            items = listOf(
                BodyMapViewOrientation.FRONT to BodyMapViewOrientation.FRONT.label,
                BodyMapViewOrientation.BACK to BodyMapViewOrientation.BACK.label,
                BodyMapViewOrientation.BOTH to BodyMapViewOrientation.BOTH.label
            ),
            selectedValue = orientation,
            onSelect = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                orientation = it
            }
        )

        // WHO Strength Coverage + Push : Pull Balance Cards
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CairnSunkenBox(
                modifier = Modifier.weight(1f),
                borderColor = if (balanceReport.meetsWhoStrengthGuideline) style.ok.copy(alpha = 0.4f) else style.line
            ) {
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = CairnIcons.CheckCircle2,
                        contentDescription = null,
                        tint = if (balanceReport.meetsWhoStrengthGuideline) style.ok else style.text2,
                        modifier = Modifier.size(15.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "WHO Strength Coverage",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = style.text
                        )
                        Text(
                            text = balanceReport.whoSummary,
                            style = MaterialTheme.typography.labelSmall,
                            color = style.text2
                        )
                    }
                }
            }
            CairnSunkenBox(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = CairnIcons.Dumbbell,
                        contentDescription = null,
                        tint = style.emberText,
                        modifier = Modifier.size(15.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Push : Pull Ratio",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = style.text
                        )
                        val ratioStr = balanceReport.pushPullRatio?.let { "${balanceReport.pushSets}:${balanceReport.pullSets} (${it}:1) · " } ?: ""
                        Text(
                            text = "$ratioStr${balanceReport.pushPullGuidance}",
                            style = MaterialTheme.typography.labelSmall,
                            color = style.text2
                        )
                    }
                }
            }
        }

        // Ember Intensity Legend
        CairnSunkenBox(contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                HeatmapLegendSwatch(color = style.heatColor(0), border = style.lineStrong, label = "Fresh (0)", textColor = style.text2)
                HeatmapLegendSwatch(color = style.heatColor(1), border = style.line, label = "Light (1–3)", textColor = style.text2)
                HeatmapLegendSwatch(color = style.heatColor(2), border = style.line, label = "Building (4–7)", textColor = style.text2)
                HeatmapLegendSwatch(color = style.heatColor(3), border = style.line, label = "Optimal (8+)", textColor = style.text2)
                HeatmapLegendSwatch(color = style.ember, border = style.text, label = "Selected", textColor = style.emberText)
            }
        }

        // Accessible 48dp Muscle Selector Chips (all 11 muscle groups with 7d sets)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            MuscleGroupKey.entries.forEach { muscle ->
                val sets = volumeMap[muscle]?.sets ?: 0
                val isSelected = selectedMuscle == muscle
                CairnSelectChip(
                    label = "${muscle.key.replaceFirstChar { it.uppercase() }} $sets",
                    selected = isSelected,
                    onClick = { toggleMuscle(muscle) },
                    isEmberHighlight = true
                )
            }
        }

        // Interactive Anterior (Front) & Posterior (Back) Canvas Diagrams
        CairnSunkenBox(contentPadding = PaddingValues(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.Top
            ) {
                if (orientation == BodyMapViewOrientation.FRONT || orientation == BodyMapViewOrientation.BOTH) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = if (orientation == BodyMapViewOrientation.BOTH) Modifier.weight(1f) else Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "ANTERIOR (FRONT)",
                            style = CairnSectionKicker,
                            color = style.text2
                        )
                        Spacer(Modifier.height(6.dp))
                        AnatomicalBodyCanvas(
                            isAnterior = true,
                            volumeMap = volumeMap,
                            selectedMuscle = selectedMuscle,
                            onTapMuscle = ::toggleMuscle,
                            modifier = Modifier
                                .widthIn(max = 200.dp)
                                .fillMaxWidth()
                                .aspectRatio(220f / 380f)
                        )
                    }
                }
                if (orientation == BodyMapViewOrientation.BACK || orientation == BodyMapViewOrientation.BOTH) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = if (orientation == BodyMapViewOrientation.BOTH) Modifier.weight(1f) else Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "POSTERIOR (BACK)",
                            style = CairnSectionKicker,
                            color = style.text2
                        )
                        Spacer(Modifier.height(6.dp))
                        AnatomicalBodyCanvas(
                            isAnterior = false,
                            volumeMap = volumeMap,
                            selectedMuscle = selectedMuscle,
                            onTapMuscle = ::toggleMuscle,
                            modifier = Modifier
                                .widthIn(max = 200.dp)
                                .fillMaxWidth()
                                .aspectRatio(220f / 380f)
                        )
                    }
                }
            }
        }

        // Interactive Selected-Muscle Inspection Card
        val currentMuscle = selectedMuscle
        if (currentMuscle != null) {
            val summary = volumeMap[currentMuscle] ?: MuscleVolumeSummary()
            CairnSunkenBox(borderColor = style.lineStrong, contentPadding = PaddingValues(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f).padding(end = 8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(style.ember)
                        )
                        Text(
                            text = currentMuscle.displayName,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = style.text
                        )
                    }
                    CairnTagBadge(
                        text = "${summary.sets} Sets This Week",
                        isEmber = true
                    )
                }

                Text(
                    text = currentMuscle.desc,
                    style = MaterialTheme.typography.bodySmall,
                    color = style.text2
                )

                HorizontalDivider(color = style.line)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Calisthenics Drivers",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = style.text2
                        )
                        Text(
                            text = currentMuscle.targets,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Medium,
                            color = style.ok
                        )
                    }
                    CairnPrimaryButton(
                        onClick = { onFilterRoutineByPattern(currentMuscle.pattern) },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text("Filter Routine", style = MaterialTheme.typography.labelSmall)
                        Spacer(Modifier.width(4.dp))
                        Icon(CairnIcons.ChevronRight, contentDescription = null, modifier = Modifier.size(14.dp))
                    }
                }

                if (summary.exercises.isNotEmpty()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(CairnIcons.CheckCircle2, contentDescription = null, tint = style.ok, modifier = Modifier.size(14.dp))
                        Text(
                            text = "Logged: ${summary.exercises.take(3).joinToString(", ")}",
                            style = MaterialTheme.typography.labelSmall,
                            color = style.text2
                        )
                    }
                }
            }
        } else {
            CairnSunkenBox {
                Text(
                    text = "Tap any muscle group above or on the diagram to inspect weekly sets and calisthenics exercises.",
                    style = MaterialTheme.typography.bodySmall,
                    color = style.text2
                )
            }
        }
    }
}

@Composable
private fun HeatmapLegendSwatch(
    color: Color,
    border: Color,
    label: String,
    textColor: Color
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(11.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(color)
                .border(1.dp, border, RoundedCornerShape(3.dp))
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontFamily = CairnMonoFamily,
            color = textColor
        )
    }
}

@Composable
private fun AnatomicalBodyCanvas(
    isAnterior: Boolean,
    volumeMap: Map<MuscleGroupKey, MuscleVolumeSummary>,
    selectedMuscle: MuscleGroupKey?,
    onTapMuscle: (MuscleGroupKey) -> Unit,
    modifier: Modifier = Modifier
) {
    val style = LocalSanctuaryStyle.current
    val sharedPath = remember { Path() }

    fun muscleFill(key: MuscleGroupKey): Color {
        if (selectedMuscle == key) return style.ember
        val sets = volumeMap[key]?.sets ?: 0
        return when {
            sets == 0 -> style.heatColor(0)
            sets < 4 -> style.heatColor(1)
            sets < 8 -> style.heatColor(2)
            else -> style.heatColor(3)
        }
    }

    fun muscleStroke(key: MuscleGroupKey): Color {
        if (selectedMuscle == key) return style.text
        val sets = volumeMap[key]?.sets ?: 0
        return if (sets == 0) style.lineStrong else style.emberText
    }

    Canvas(
        modifier = modifier
            .pointerInput(isAnterior) {
                detectTapGestures { offset ->
                    val lx = (offset.x / size.width.coerceAtLeast(1)) * 220f
                    val ly = (offset.y / size.height.coerceAtLeast(1)) * 380f
                    val hit = if (isAnterior) hitTestAnterior(lx, ly) else hitTestPosterior(lx, ly)
                    if (hit != null) onTapMuscle(hit)
                }
            }
            .semantics {
                contentDescription = if (isAnterior) {
                    "Anterior interactive muscle stimulus diagram"
                } else {
                    "Posterior interactive muscle stimulus diagram"
                }
            }
    ) {
        val sx = size.width / 220f
        val sy = size.height / 380f
        val baseStroke = Stroke(width = 1.25f * sx, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val thinStroke = Stroke(width = 0.9f * sx, cap = StrokeCap.Round, join = StrokeJoin.Round)

        fun DrawScope.fillAndStroke(fillColor: Color, strokeColor: Color, build: Path.(Float, Float) -> Unit) {
            sharedPath.reset()
            sharedPath.build(sx, sy)
            drawPath(sharedPath, color = fillColor, style = Fill)
            drawPath(sharedPath, color = strokeColor, style = baseStroke)
        }

        if (isAnterior) {
            // Head & Neck & Clavicles
            fillAndStroke(style.surface, style.lineStrong) { w, h ->
                moveTo(110f * w, 16f * h)
                cubicTo(96f * w, 16f * h, 92f * w, 28f * h, 94f * w, 42f * h)
                cubicTo(95f * w, 50f * h, 102f * w, 58f * h, 110f * w, 60f * h)
                cubicTo(118f * w, 58f * h, 125f * w, 50f * h, 126f * w, 42f * h)
                cubicTo(128f * w, 28f * h, 124f * w, 16f * h, 110f * w, 16f * h)
                close()
            }
            fillAndStroke(style.surface, style.line) { w, h ->
                moveTo(102f * w, 55f * h); lineTo(100f * w, 70f * h); lineTo(120f * w, 70f * h); lineTo(118f * w, 55f * h); close()
            }
            sharedPath.reset()
            sharedPath.moveTo(109f * sx, 70f * sy); sharedPath.cubicTo(95f * sx, 68f * sy, 76f * sx, 64f * sy, 66f * sx, 73f * sy)
            sharedPath.moveTo(111f * sx, 70f * sy); sharedPath.cubicTo(125f * sx, 68f * sy, 144f * sx, 64f * sy, 154f * sx, 73f * sy)
            drawPath(sharedPath, color = style.lineStrong, style = thinStroke)

            // Shoulders
            val shFill = muscleFill(MuscleGroupKey.SHOULDERS)
            val shStroke = muscleStroke(MuscleGroupKey.SHOULDERS)
            fillAndStroke(shFill, shStroke) { w, h ->
                moveTo(66f * w, 73f * h)
                cubicTo(52f * w, 75f * h, 41f * w, 86f * h, 39f * w, 100f * h)
                cubicTo(38f * w, 111f * h, 44f * w, 120f * h, 52f * w, 124f * h)
                cubicTo(56f * w, 116f * h, 61f * w, 98f * h, 67f * w, 82f * h)
                close()
            }
            fillAndStroke(shFill, shStroke) { w, h ->
                moveTo(154f * w, 73f * h)
                cubicTo(168f * w, 75f * h, 179f * w, 86f * h, 181f * w, 100f * h)
                cubicTo(182f * w, 111f * h, 176f * w, 120f * h, 168f * w, 124f * h)
                cubicTo(164f * w, 116f * h, 159f * w, 98f * h, 153f * w, 82f * h)
                close()
            }

            // Chest
            val chFill = muscleFill(MuscleGroupKey.CHEST)
            val chStroke = muscleStroke(MuscleGroupKey.CHEST)
            fillAndStroke(chFill, chStroke) { w, h ->
                moveTo(67f * w, 75f * h)
                cubicTo(84f * w, 72f * h, 107f * w, 72f * h, 108f * w, 76f * h)
                cubicTo(109f * w, 94f * h, 108f * w, 112f * h, 106f * w, 116f * h)
                cubicTo(94f * w, 118f * h, 74f * w, 117f * h, 63f * w, 103f * h)
                cubicTo(61f * w, 92f * h, 63f * w, 83f * h, 67f * w, 75f * h)
                close()
            }
            fillAndStroke(chFill, chStroke) { w, h ->
                moveTo(153f * w, 75f * h)
                cubicTo(136f * w, 72f * h, 113f * w, 72f * h, 112f * w, 76f * h)
                cubicTo(111f * w, 94f * h, 112f * w, 112f * h, 114f * w, 116f * h)
                cubicTo(126f * w, 118f * h, 146f * w, 117f * h, 157f * w, 103f * h)
                cubicTo(159f * w, 92f * h, 157f * w, 83f * h, 153f * w, 75f * h)
                close()
            }
            drawLine(style.bg, Offset(110f * sx, 73f * sy), Offset(110f * sx, 117f * sy), strokeWidth = 1.5f * sx)

            // Biceps
            val biFill = muscleFill(MuscleGroupKey.BICEPS)
            val biStroke = muscleStroke(MuscleGroupKey.BICEPS)
            fillAndStroke(biFill, biStroke) { w, h ->
                moveTo(45f * w, 112f * h)
                cubicTo(40f * w, 125f * h, 41f * w, 142f * h, 47f * w, 155f * h)
                cubicTo(54f * w, 151f * h, 58f * w, 139f * h, 56f * w, 121f * h)
                cubicTo(55f * w, 116f * h, 50f * w, 113f * h, 45f * w, 112f * h)
                close()
            }
            fillAndStroke(biFill, biStroke) { w, h ->
                moveTo(175f * w, 112f * h)
                cubicTo(180f * w, 125f * h, 179f * w, 142f * h, 173f * w, 155f * h)
                cubicTo(166f * w, 151f * h, 162f * w, 139f * h, 164f * w, 121f * h)
                cubicTo(165f * w, 116f * h, 170f * w, 113f * h, 175f * w, 112f * h)
                close()
            }

            // Forearms & Hands
            fillAndStroke(style.surface, style.line) { w, h ->
                moveTo(46f * w, 156f * h); cubicTo(37f * w, 174f * h, 37f * w, 199f * h, 43f * w, 213f * h); cubicTo(48f * w, 213f * h, 53f * w, 195f * h, 54f * w, 171f * h); close()
            }
            fillAndStroke(style.surface, style.line) { w, h ->
                moveTo(174f * w, 156f * h); cubicTo(183f * w, 174f * h, 183f * w, 199f * h, 177f * w, 213f * h); cubicTo(172f * w, 213f * h, 167f * w, 195f * h, 166f * w, 171f * h); close()
            }
            fillAndStroke(style.surface, style.line) { w, h ->
                moveTo(42f * w, 214f * h); lineTo(37f * w, 230f * h); lineTo(46f * w, 230f * h); lineTo(47f * w, 215f * h); close()
            }
            fillAndStroke(style.surface, style.line) { w, h ->
                moveTo(178f * w, 214f * h); lineTo(183f * w, 230f * h); lineTo(174f * w, 230f * h); lineTo(173f * w, 215f * h); close()
            }

            // Abs (3 paired rectus segments + oblique contour)
            val abFill = muscleFill(MuscleGroupKey.ABS)
            val abStroke = muscleStroke(MuscleGroupKey.ABS)
            val absBands = listOf(
                Triple(89f to 118f, 107f to 133f, 89f to 130f),
                Triple(88f to 135f, 107f to 152f, 88f to 148f),
                Triple(90f to 154f, 106f to 172f, 92f to 169f)
            )
            absBands.forEach { (tl, br, _) ->
                drawRoundRect(
                    color = abFill,
                    topLeft = Offset(tl.first * sx, tl.second * sy),
                    size = Size((br.first - tl.first) * sx, (br.second - tl.second) * sy),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(3f * sx, 3f * sy)
                )
                drawRoundRect(
                    color = abStroke,
                    topLeft = Offset(tl.first * sx, tl.second * sy),
                    size = Size((br.first - tl.first) * sx, (br.second - tl.second) * sy),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(3f * sx, 3f * sy),
                    style = thinStroke
                )
                val rxStart = 220f - br.first
                val rxEnd = 220f - tl.first
                drawRoundRect(
                    color = abFill,
                    topLeft = Offset(rxStart * sx, tl.second * sy),
                    size = Size((rxEnd - rxStart) * sx, (br.second - tl.second) * sy),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(3f * sx, 3f * sy)
                )
                drawRoundRect(
                    color = abStroke,
                    topLeft = Offset(rxStart * sx, tl.second * sy),
                    size = Size((rxEnd - rxStart) * sx, (br.second - tl.second) * sy),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(3f * sx, 3f * sy),
                    style = thinStroke
                )
            }
            sharedPath.reset()
            sharedPath.moveTo(76f * sx, 146f * sy); sharedPath.cubicTo(81f * sx, 163f * sy, 91f * sx, 180f * sy, 104f * sx, 186f * sy)
            sharedPath.moveTo(144f * sx, 146f * sy); sharedPath.cubicTo(139f * sx, 163f * sy, 129f * sx, 180f * sy, 116f * sx, 186f * sy)
            drawPath(sharedPath, color = abStroke, style = baseStroke)

            // Pelvis
            fillAndStroke(style.surface, style.line) { w, h ->
                moveTo(85f * w, 186f * h); cubicTo(100f * w, 190f * h, 120f * w, 190f * h, 135f * w, 186f * h)
                lineTo(134f * w, 200f * h); cubicTo(114f * w, 206f * h, 106f * w, 206f * h, 86f * w, 200f * h); close()
            }

            // Quads
            val qFill = muscleFill(MuscleGroupKey.QUADS)
            val qStroke = muscleStroke(MuscleGroupKey.QUADS)
            fillAndStroke(qFill, qStroke) { w, h ->
                moveTo(82f * w, 200f * h)
                cubicTo(69f * w, 220f * h, 67f * w, 250f * h, 77f * w, 274f * h)
                cubicTo(84f * w, 278f * h, 92f * w, 278f * h, 98f * w, 274f * h)
                cubicTo(106f * w, 244f * h, 106f * w, 220f * h, 102f * w, 202f * h)
                close()
            }
            fillAndStroke(qFill, qStroke) { w, h ->
                moveTo(138f * w, 200f * h)
                cubicTo(151f * w, 220f * h, 153f * w, 250f * h, 143f * w, 274f * h)
                cubicTo(136f * w, 278f * h, 128f * w, 278f * h, 122f * w, 274f * h)
                cubicTo(114f * w, 244f * h, 114f * w, 220f * h, 118f * w, 202f * h)
                close()
            }

            // Knees
            drawOval(style.surface, topLeft = Offset(82.5f * sx, 277.5f * sy), size = Size(11f * sx, 13f * sy))
            drawOval(style.line, topLeft = Offset(82.5f * sx, 277.5f * sy), size = Size(11f * sx, 13f * sy), style = thinStroke)
            drawOval(style.surface, topLeft = Offset(126.5f * sx, 277.5f * sy), size = Size(11f * sx, 13f * sy))
            drawOval(style.line, topLeft = Offset(126.5f * sx, 277.5f * sy), size = Size(11f * sx, 13f * sy), style = thinStroke)

            // Calves
            val cFill = muscleFill(MuscleGroupKey.CALVES)
            val cStroke = muscleStroke(MuscleGroupKey.CALVES)
            fillAndStroke(cFill, cStroke) { w, h ->
                moveTo(83f * w, 294f * h); cubicTo(73f * w, 313f * h, 74f * w, 338f * h, 83f * w, 358f * h)
                cubicTo(89f * w, 358f * h, 95f * w, 342f * h, 94f * w, 320f * h); cubicTo(93f * w, 303f * h, 92f * w, 295f * h, 91f * w, 294f * h); close()
            }
            fillAndStroke(cFill, cStroke) { w, h ->
                moveTo(137f * w, 294f * h); cubicTo(147f * w, 313f * h, 146f * w, 338f * h, 137f * w, 358f * h)
                cubicTo(131f * w, 358f * h, 125f * w, 342f * h, 126f * w, 320f * h); cubicTo(127f * w, 303f * h, 128f * w, 295f * h, 129f * w, 294f * h); close()
            }

            // Feet
            fillAndStroke(style.surface, style.line) { w, h ->
                moveTo(78f * w, 359f * h); lineTo(70f * w, 372f * h); lineTo(91f * w, 372f * h); lineTo(88f * w, 359f * h); close()
            }
            fillAndStroke(style.surface, style.line) { w, h ->
                moveTo(142f * w, 359f * h); lineTo(150f * w, 372f * h); lineTo(129f * w, 372f * h); lineTo(132f * w, 359f * h); close()
            }
        } else {
            // Posterior Head & Neck
            fillAndStroke(style.surface, style.lineStrong) { w, h ->
                moveTo(110f * w, 16f * h)
                cubicTo(96f * w, 16f * h, 92f * w, 28f * h, 94f * w, 42f * h)
                cubicTo(95f * w, 50f * h, 102f * w, 58f * h, 110f * w, 60f * h)
                cubicTo(118f * w, 58f * h, 125f * w, 50f * h, 126f * w, 42f * h)
                cubicTo(128f * w, 28f * h, 124f * w, 16f * h, 110f * w, 16f * h)
                close()
            }
            fillAndStroke(style.surface, style.line) { w, h ->
                moveTo(104f * w, 53f * h); lineTo(102f * w, 67f * h); lineTo(118f * w, 67f * h); lineTo(116f * w, 53f * h); close()
            }

            // Upper Back (Traps & Rhomboids)
            fillAndStroke(muscleFill(MuscleGroupKey.BACK), muscleStroke(MuscleGroupKey.BACK)) { w, h ->
                moveTo(103f * w, 54f * h)
                cubicTo(107f * w, 51f * h, 113f * w, 51f * h, 117f * w, 54f * h)
                lineTo(145f * w, 72f * h)
                cubicTo(133f * w, 83f * h, 117f * w, 104f * h, 110f * w, 115f * h)
                cubicTo(103f * w, 104f * h, 87f * w, 83f * h, 75f * w, 72f * h)
                close()
            }

            // Rear Delts
            val rdFill = muscleFill(MuscleGroupKey.SHOULDERS)
            val rdStroke = muscleStroke(MuscleGroupKey.SHOULDERS)
            fillAndStroke(rdFill, rdStroke) { w, h ->
                moveTo(74f * w, 72f * h); cubicTo(59f * w, 76f * h, 43f * w, 88f * h, 41f * w, 101f * h)
                cubicTo(44f * w, 110f * h, 52f * w, 116f * h, 57f * w, 118f * h); cubicTo(62f * w, 105f * h, 68f * w, 89f * h, 74f * w, 76f * h); close()
            }
            fillAndStroke(rdFill, rdStroke) { w, h ->
                moveTo(146f * w, 72f * h); cubicTo(161f * w, 76f * h, 177f * w, 88f * h, 179f * w, 101f * h)
                cubicTo(176f * w, 110f * h, 168f * w, 116f * h, 163f * w, 118f * h); cubicTo(158f * w, 105f * h, 152f * w, 89f * h, 146f * w, 76f * h); close()
            }

            // Lats
            val latFill = muscleFill(MuscleGroupKey.LATS)
            val latStroke = muscleStroke(MuscleGroupKey.LATS)
            fillAndStroke(latFill, latStroke) { w, h ->
                moveTo(71f * w, 85f * h); cubicTo(57f * w, 108f * h, 61f * w, 137f * h, 75f * w, 161f * h)
                cubicTo(88f * w, 161f * h, 98f * w, 153f * h, 106f * w, 143f * h); cubicTo(104f * w, 122f * h, 92f * w, 98f * h, 77f * w, 85f * h); close()
            }
            fillAndStroke(latFill, latStroke) { w, h ->
                moveTo(149f * w, 85f * h); cubicTo(163f * w, 108f * h, 159f * w, 137f * h, 145f * w, 161f * h)
                cubicTo(132f * w, 161f * h, 122f * w, 153f * h, 114f * w, 143f * h); cubicTo(116f * w, 122f * h, 128f * w, 98f * h, 143f * w, 85f * h); close()
            }
            drawLine(style.bg, Offset(110f * sx, 67f * sy), Offset(110f * sx, 183f * sy), strokeWidth = 1.5f * sx)

            // Triceps
            val triFill = muscleFill(MuscleGroupKey.TRICEPS)
            val triStroke = muscleStroke(MuscleGroupKey.TRICEPS)
            fillAndStroke(triFill, triStroke) { w, h ->
                moveTo(43f * w, 106f * h); cubicTo(38f * w, 122f * h, 41f * w, 144f * h, 47f * w, 156f * h)
                cubicTo(53f * w, 154f * h, 57f * w, 142f * h, 57f * w, 122f * h); close()
            }
            fillAndStroke(triFill, triStroke) { w, h ->
                moveTo(177f * w, 106f * h); cubicTo(182f * w, 122f * h, 179f * w, 144f * h, 173f * w, 156f * h)
                cubicTo(167f * w, 154f * h, 163f * w, 142f * h, 163f * w, 122f * h); close()
            }

            // Forearms & Lower Back
            fillAndStroke(style.surface, style.line) { w, h ->
                moveTo(47f * w, 158f * h); cubicTo(38f * w, 176f * h, 38f * w, 200f * h, 44f * w, 214f * h); cubicTo(48f * w, 214f * h, 53f * w, 196f * h, 54f * w, 172f * h); close()
            }
            fillAndStroke(style.surface, style.line) { w, h ->
                moveTo(173f * w, 158f * h); cubicTo(182f * w, 176f * h, 182f * w, 200f * h, 176f * w, 214f * h); cubicTo(172f * w, 214f * h, 167f * w, 196f * h, 166f * w, 172f * h); close()
            }
            fillAndStroke(style.surface, style.line) { w, h ->
                moveTo(97f * w, 161f * h); lineTo(123f * w, 161f * h); lineTo(121f * w, 185f * h); lineTo(99f * w, 185f * h); close()
            }

            // Glutes
            val glFill = muscleFill(MuscleGroupKey.GLUTES)
            val glStroke = muscleStroke(MuscleGroupKey.GLUTES)
            fillAndStroke(glFill, glStroke) { w, h ->
                moveTo(76f * w, 186f * h); cubicTo(68f * w, 202f * h, 71f * w, 226f * h, 91f * w, 233f * h)
                cubicTo(104f * w, 235f * h, 108f * w, 227f * h, 109f * w, 190f * h); close()
            }
            fillAndStroke(glFill, glStroke) { w, h ->
                moveTo(144f * w, 186f * h); cubicTo(152f * w, 202f * h, 149f * w, 226f * h, 129f * w, 233f * h)
                cubicTo(116f * w, 235f * h, 112f * w, 227f * h, 111f * w, 190f * h); close()
            }
            drawLine(style.bg, Offset(110f * sx, 188f * sy), Offset(110f * sx, 234f * sy), strokeWidth = 1.5f * sx)

            // Hamstrings
            val hmFill = muscleFill(MuscleGroupKey.HAMSTRINGS)
            val hmStroke = muscleStroke(MuscleGroupKey.HAMSTRINGS)
            fillAndStroke(hmFill, hmStroke) { w, h ->
                moveTo(82f * w, 235f * h); cubicTo(73f * w, 251f * h, 75f * w, 271f * h, 83f * w, 283f * h)
                cubicTo(91f * w, 285f * h, 97f * w, 281f * h, 103f * w, 275f * h); cubicTo(104f * w, 257f * h, 102f * w, 243f * h, 98f * w, 235f * h); close()
            }
            fillAndStroke(hmFill, hmStroke) { w, h ->
                moveTo(138f * w, 235f * h); cubicTo(147f * w, 251f * h, 145f * w, 271f * h, 137f * w, 283f * h)
                cubicTo(129f * w, 285f * h, 123f * w, 281f * h, 117f * w, 275f * h); cubicTo(116f * w, 257f * h, 118f * w, 243f * h, 122f * w, 235f * h); close()
            }

            // Posterior Calves
            val pcFill = muscleFill(MuscleGroupKey.CALVES)
            val pcStroke = muscleStroke(MuscleGroupKey.CALVES)
            fillAndStroke(pcFill, pcStroke) { w, h ->
                moveTo(82f * w, 292f * h); cubicTo(72f * w, 310f * h, 74f * w, 334f * h, 83f * w, 356f * h)
                cubicTo(89f * w, 356f * h, 96f * w, 338f * h, 96f * w, 318f * h); cubicTo(96f * w, 304f * h, 94f * w, 294f * h, 92f * w, 292f * h); close()
            }
            fillAndStroke(pcFill, pcStroke) { w, h ->
                moveTo(138f * w, 292f * h); cubicTo(148f * w, 310f * h, 146f * w, 334f * h, 137f * w, 356f * h)
                cubicTo(131f * w, 356f * h, 124f * w, 338f * h, 124f * w, 318f * h); cubicTo(124f * w, 304f * h, 126f * w, 294f * h, 128f * w, 292f * h); close()
            }

            // Feet
            fillAndStroke(style.surface, style.line) { w, h ->
                moveTo(81f * w, 358f * h); lineTo(72f * w, 372f * h); lineTo(92f * w, 372f * h); lineTo(91f * w, 358f * h); close()
            }
            fillAndStroke(style.surface, style.line) { w, h ->
                moveTo(139f * w, 358f * h); lineTo(148f * w, 372f * h); lineTo(128f * w, 372f * h); lineTo(129f * w, 358f * h); close()
            }
        }
    }
}

private fun hitTestAnterior(x: Float, y: Float): MuscleGroupKey? = when {
    y in 72f..125f && (x in 36f..64f || x in 156f..184f) -> MuscleGroupKey.SHOULDERS
    y in 72f..118f && x in 63f..157f -> MuscleGroupKey.CHEST
    y in 112f..158f && (x in 38f..60f || x in 160f..182f) -> MuscleGroupKey.BICEPS
    y in 118f..186f && x in 76f..144f -> MuscleGroupKey.ABS
    y in 200f..278f && (x in 66f..106f || x in 114f..154f) -> MuscleGroupKey.QUADS
    y in 292f..360f && (x in 72f..96f || x in 124f..148f) -> MuscleGroupKey.CALVES
    else -> null
}

private fun hitTestPosterior(x: Float, y: Float): MuscleGroupKey? = when {
    y in 50f..98f && x in 75f..145f -> MuscleGroupKey.BACK
    y in 70f..118f && (x in 38f..74f || x in 146f..182f) -> MuscleGroupKey.SHOULDERS
    y in 84f..162f && (x in 58f..106f || x in 114f..162f) -> MuscleGroupKey.LATS
    y in 105f..158f && (x in 36f..58f || x in 162f..184f) -> MuscleGroupKey.TRICEPS
    y in 185f..235f && (x in 68f..109f || x in 111f..152f) -> MuscleGroupKey.GLUTES
    y in 235f..286f && (x in 72f..104f || x in 116f..148f) -> MuscleGroupKey.HAMSTRINGS
    y in 290f..358f && (x in 70f..98f || x in 122f..150f) -> MuscleGroupKey.CALVES
    else -> null
}
