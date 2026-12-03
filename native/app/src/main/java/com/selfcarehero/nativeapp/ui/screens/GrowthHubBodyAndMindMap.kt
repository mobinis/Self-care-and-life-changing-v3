package com.selfcarehero.nativeapp.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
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
import com.selfcarehero.nativeapp.domain.WorkoutSet
import com.selfcarehero.nativeapp.ui.SanctuaryViewModel
import com.selfcarehero.nativeapp.ui.theme.CairnStatusWarn
import com.selfcarehero.nativeapp.ui.theme.InkEmberDarkWarn
import kotlinx.coroutines.delay
import kotlin.math.max
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CalisthenicsWorkoutHubSection(
    appState: AppState,
    viewModel: SanctuaryViewModel
) {
    var workoutTab by rememberSaveable { mutableStateOf("heatmap") } // heatmap | split | routines | exercises | history
    var patternFilter by rememberSaveable { mutableStateOf("all") }
    var exerciseQuery by remember { mutableStateOf("") }
    var activeTemplateForPlayer by remember { mutableStateOf<WorkoutRoutineTemplate?>(null) }
    var showPlayer by remember { mutableStateOf(false) }
    var showCustomExerciseDialog by remember { mutableStateOf(false) }
    var showTemplateDialog by remember { mutableStateOf(false) }

    val weeklySplit = remember {
        mutableStateListOf(
            "Mon" to "push",
            "Tue" to "pull",
            "Wed" to "core",
            "Thu" to "push",
            "Fri" to "pull",
            "Sat" to "legs",
            "Sun" to "mobility"
        )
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
        title = "CALISTHENICS & PHYSICAL STUDIO",
        actionLabel = "Quick Start",
        onAction = { activeTemplateForPlayer = null; showPlayer = true }
    ) {
        Text(
            "$totalSessions sessions • $totalReps total reps • ${totalMinutes}m logged",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = {
                    activeTemplateForPlayer = null
                    showPlayer = true
                },
                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
            ) {
                Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Quick Workout", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            OutlinedButton(
                onClick = { showTemplateDialog = true },
                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("New Routine", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }

        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(
                "heatmap" to "Muscle Map",
                "split" to "Weekly Split",
                "routines" to "Routines (${appState.workoutTemplates.size})",
                "exercises" to "Exercises (${appState.exerciseLibrary.size})",
                "history" to "History ($totalSessions)"
            ).forEach { (id, label) ->
                val active = workoutTab == id
                FilterChip(
                    selected = active,
                    onClick = { workoutTab = id },
                    label = { Text(label, fontSize = 11.sp, maxLines = 1) },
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
        val darkTheme = isSystemInDarkTheme()

        when (workoutTab) {
            "heatmap" -> {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (balanceReport.meetsWhoStrengthGuideline) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("WEEKLY STRENGTH BALANCE (7D)", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        Text(balanceReport.whoSummary, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                        val ratioStr = balanceReport.pushPullRatio?.let { " • Ratio ${it}:1" } ?: ""
                        Text(
                            "Push:Pull (${balanceReport.pushSets}:${balanceReport.pullSets}$ratioStr) — ${balanceReport.pushPullGuidance}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Text("MUSCLE STIMULUS ZONES (SCHOENFELD 2017)", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                val primaryColor = MaterialTheme.colorScheme.primary
                val passColor = MaterialTheme.colorScheme.tertiary
                val warnColor = if (darkTheme) InkEmberDarkWarn else CairnStatusWarn
                val trackColor = MaterialTheme.colorScheme.surfaceVariant
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    balanceReport.groups.forEach { g ->
                        val ratio = (g.weeklySets.toFloat() / 20f).coerceIn(0f, 1f)
                        val barColor = when (g.stimulusZone) {
                            WeeklyStimulusZone.OPTIMAL_10_20 -> passColor
                            WeeklyStimulusZone.HIGH_20_PLUS -> warnColor
                            else -> primaryColor
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(g.label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                Text("${g.weeklySets} sets • ${g.zoneLabel}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Canvas(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(10.dp)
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
                Text("ALL-TIME PATTERN REPS", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                val maxReps = max(1, patternVolumes.values.maxOrNull() ?: 1)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    patternVolumes.forEach { (pat, reps) ->
                        val ratio = (reps.toFloat() / maxReps).coerceIn(0f, 1f)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(pat.uppercase(), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.width(68.dp))
                            Canvas(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(14.dp)
                                    .semantics { contentDescription = "${pat.uppercase()}: $reps reps" }
                            ) {
                                drawRoundRect(color = trackColor, size = size)
                                drawRoundRect(
                                    color = primaryColor,
                                    size = size.copy(width = size.width * ratio)
                                )
                            }
                            Text("$reps reps", style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(56.dp))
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
                        Text(day, fontWeight = FontWeight.Bold, modifier = Modifier.width(42.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.weight(1f)) {
                            options.forEach { opt ->
                                FilterChip(
                                    selected = currentPat == opt,
                                    onClick = { weeklySplit[idx] = day to opt },
                                    label = { Text(opt, fontSize = 10.sp) }
                                )
                            }
                        }
                    }
                }
            }
            "routines" -> {
                if (appState.workoutTemplates.isEmpty()) {
                    Text("No saved workout templates yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                appState.workoutTemplates.forEach { tpl ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${tpl.icon} ${tpl.name}", fontWeight = FontWeight.Bold)
                                Text(
                                    "${tpl.exercises.size} exercises • ~${tpl.estimatedMinutes}m",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Button(
                                onClick = { activeTemplateForPlayer = tpl; showPlayer = true },
                                modifier = Modifier.heightIn(min = 48.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                            ) { Text("Start", fontSize = 11.sp) }
                            if (tpl.isCustom == true) {
                                IconButton(onClick = { viewModel.deleteWorkoutTemplate(tpl.id) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete Routine", tint = MaterialTheme.colorScheme.error)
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
                    OutlinedButton(onClick = { showCustomExerciseDialog = true }, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text("+ Custom")
                    }
                }
                Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("all", "push", "pull", "legs", "core", "cardio", "mobility").forEach { pat ->
                        FilterChip(
                            selected = patternFilter == pat,
                            onClick = { patternFilter = pat },
                            label = { Text(pat.uppercase(), fontSize = 10.sp) },
                            modifier = Modifier.heightIn(min = 48.dp)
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
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                filtered.take(25).forEach { ex ->
                    Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                Text("${ex.icon} ${ex.name}", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
                                Text("${ex.pattern.uppercase()} • ${ex.defaultSets}x${ex.defaultReps}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            }
                            Text("Primary: ${ex.primaryMuscle} (${ex.equipment})", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (ex.formCues.isNotEmpty()) {
                                Text("Cue: ${ex.formCues.first()}", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
            "history" -> {
                if (appState.workoutSessions.isEmpty()) {
                    Text("Complete a workout to see your session logs & personal bests.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                appState.workoutSessions.take(15).forEach { sess ->
                    Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("💪 ${sess.routineName}", fontWeight = FontWeight.Bold)
                                Text("${sess.date} • ${sess.durationMinutes}m • ${sess.totalVolumeReps} reps", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text("+${sess.xpEarned} XP", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelSmall)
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
                        sets = (1..tex.sets).map { s -> WorkoutSet(s, tex.targetReps, tex.targetWeightKg ?: 0.0, false) }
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
        Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "💪 Live Interval Workout Player",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.semantics { heading() }
                )
                OutlinedTextField(value = routineName, onValueChange = { routineName = it }, label = { Text("Session Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())

                Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                "PHASE: ${phase.uppercase()}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text("${remainingSeconds}s", fontSize = 28.sp, fontWeight = FontWeight.Bold)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Button(onClick = { timerRunning = !timerRunning }, modifier = Modifier.heightIn(min = 48.dp)) {
                                Icon(if (timerRunning) Icons.Default.Pause else Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(if (timerRunning) "Pause" else "Pacer")
                            }
                            OutlinedButton(
                                onClick = {
                                    phase = when (phase) {
                                        "prep" -> "work"
                                        "work" -> "rest"
                                        else -> "work"
                                    }
                                    remainingSeconds = if (phase == "rest") restDefault else 45
                                },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) { Text("Skip") }
                        }
                    }
                }

                exerciseLogs.forEachIndexed { exIdx, log ->
                    Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                        Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("${log.icon} ${log.exerciseName}", fontWeight = FontWeight.Bold)
                            log.sets.forEachIndexed { setIdx, st ->
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                    Checkbox(
                                        checked = st.isCompleted,
                                        onCheckedChange = { checked ->
                                            val updatedSets = log.sets.toMutableList()
                                            updatedSets[setIdx] = st.copy(isCompleted = checked)
                                            exerciseLogs[exIdx] = log.copy(sets = updatedSets)
                                        }
                                    )
                                    Text("Set ${st.setNumber}", style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(42.dp))
                                    OutlinedButton(
                                        onClick = {
                                            val updatedSets = log.sets.toMutableList()
                                            updatedSets[setIdx] = st.copy(reps = max(1, st.reps - 1))
                                            exerciseLogs[exIdx] = log.copy(sets = updatedSets)
                                        },
                                        modifier = Modifier.heightIn(min = 48.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                    ) { Text("-", modifier = Modifier.semantics { contentDescription = "Decrease reps for ${log.exerciseName} set ${st.setNumber}" }) }
                                    Text("${st.reps}r", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
                                    OutlinedButton(
                                        onClick = {
                                            val updatedSets = log.sets.toMutableList()
                                            updatedSets[setIdx] = st.copy(reps = st.reps + 1)
                                            exerciseLogs[exIdx] = log.copy(sets = updatedSets)
                                        },
                                        modifier = Modifier.heightIn(min = 48.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                    ) { Text("+", modifier = Modifier.semantics { contentDescription = "Increase reps for ${log.exerciseName} set ${st.setNumber}" }) }
                                }
                            }
                        }
                    }
                }

                val rpeStep = ((overallRpe * 2f).roundToInt() / 2.0).coerceIn(5.0, 10.0)
                val rpeGuide = WorkoutScienceEngine.getRpeAutoregulationGuidance(rpeStep)
                Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Session Effort: RPE $rpeStep (${rpeGuide.rirLabel})", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        Slider(
                            value = overallRpe,
                            onValueChange = { overallRpe = it },
                            valueRange = 5f..10f,
                            steps = 9
                        )
                        Text(rpeGuide.guidance, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Workout Notes / PR feeling") }, modifier = Modifier.fillMaxWidth())

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text("Cancel") }
                    Button(
                        onClick = {
                            phase = "complete"
                            val mins = max(5, elapsedTotalSeconds / 60)
                            onSaveSession(routineName, mins, exerciseLogs.toList(), notes.takeIf { it.isNotBlank() }, rpeStep)
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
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
    var name by rememberSaveable { mutableStateOf("") }
    var nameError by remember { mutableStateOf<String?>(null) }
    var pattern by rememberSaveable { mutableStateOf("push") }
    var muscle by rememberSaveable { mutableStateOf("Chest & Triceps") }
    var equipment by rememberSaveable { mutableStateOf("Bodyweight") }
    var setsStr by rememberSaveable { mutableStateOf("3") }
    var repsStr by rememberSaveable { mutableStateOf("10") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Add Custom Exercise", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.semantics { heading() })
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
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("push", "pull", "legs", "core", "cardio", "mobility").forEach { pat ->
                        FilterChip(selected = pattern == pat, onClick = { pattern = pat }, label = { Text(pat.uppercase(), fontSize = 10.sp) })
                    }
                }
                OutlinedTextField(value = muscle, onValueChange = { muscle = it }, label = { Text("Primary Muscle") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = equipment, onValueChange = { equipment = it }, label = { Text("Equipment") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = setsStr, onValueChange = { setsStr = it.filter(Char::isDigit) }, label = { Text("Sets") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = repsStr, onValueChange = { repsStr = it.filter(Char::isDigit) }, label = { Text("Reps") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text("Cancel") }
                    Button(
                        onClick = {
                            if (name.isBlank()) {
                                nameError = "Enter an exercise name."
                            } else {
                                onSave(name, pattern, muscle, equipment, setsStr.toIntOrNull() ?: 3, repsStr.toIntOrNull() ?: 10)
                                onDismiss()
                            }
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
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
    var name by rememberSaveable { mutableStateOf("") }
    var desc by rememberSaveable { mutableStateOf("") }
    var minsStr by rememberSaveable { mutableStateOf("30") }
    var formError by remember { mutableStateOf<String?>(null) }
    val selectedIds = remember { mutableStateListOf<String>() }

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Create Workout Routine", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.semantics { heading() })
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
                Text("Select Exercises", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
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
                        Checkbox(checked = checked, onCheckedChange = {
                            if (it) selectedIds.add(ex.id) else selectedIds.remove(ex.id)
                            if (formError != null && selectedIds.isNotEmpty() && name.isNotBlank()) formError = null
                        })
                        Text("${ex.icon} ${ex.name} (${ex.pattern})", style = MaterialTheme.typography.bodySmall)
                    }
                }
                formError?.let { err ->
                    Text(err, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text("Cancel") }
                    Button(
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
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) { Text("Create") }
                }
            }
        }
    }
}
