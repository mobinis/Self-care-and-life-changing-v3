package com.selfcarehero.nativeapp.ui.screens

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import com.selfcarehero.nativeapp.domain.WeeklyStimulusZone
import com.selfcarehero.nativeapp.domain.WorkoutScienceEngine
import com.selfcarehero.nativeapp.ui.theme.CairnStatusPass
import com.selfcarehero.nativeapp.ui.theme.CairnStatusWarn
import kotlin.math.roundToInt
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.ExerciseItem
import com.selfcarehero.nativeapp.domain.NodeItem
import com.selfcarehero.nativeapp.domain.WorkoutExerciseLog
import com.selfcarehero.nativeapp.domain.WorkoutRoutineExercise
import com.selfcarehero.nativeapp.domain.WorkoutRoutineTemplate
import com.selfcarehero.nativeapp.domain.WorkoutSet
import com.selfcarehero.nativeapp.ui.SanctuaryViewModel
import com.selfcarehero.nativeapp.ui.theme.CairnPillarBody
import com.selfcarehero.nativeapp.ui.theme.CairnPillarBuild
import com.selfcarehero.nativeapp.ui.theme.CairnPillarCare
import com.selfcarehero.nativeapp.ui.theme.CairnPillarFaith
import com.selfcarehero.nativeapp.ui.theme.CairnPillarLearn
import com.selfcarehero.nativeapp.ui.theme.CairnPillarMind
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

private data class OrbitalLayoutNode(
    val id: String,
    val label: String,
    val emoji: String,
    val kind: String, // "center" | "pillar" | "skill"
    val x: Float,
    val y: Float,
    val radius: Float,
    val color: Color,
    val parentPos: Offset? = null,
    val nodeItem: NodeItem? = null
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MindMapOrbitalCanvasSection(
    appState: AppState,
    viewModel: SanctuaryViewModel,
    onAddSkillForPillar: (String) -> Unit
) {
    var viewMode by rememberSaveable { mutableStateOf("canvas") } // canvas | radial | tree
    var pillarFilter by rememberSaveable { mutableStateOf("all") }
    var zoom by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }
    var selectedNodeId by remember { mutableStateOf<String?>(null) }
    var metadataEditTarget by remember { mutableStateOf<NodeItem?>(null) }

    val rootPillars = remember(appState.nodes) {
        appState.nodes.filter { it.p == "0" && it.isArchived != true }
    }
    val childNodes = remember(appState.nodes) {
        appState.nodes.filter { it.p != "0" && it.isArchived != true }
    }

    val pillarColors = remember {
        mapOf(
            "learn" to CairnPillarLearn,
            "build" to CairnPillarBuild,
            "body" to CairnPillarBody,
            "mind" to CairnPillarMind,
            "care" to CairnPillarCare,
            "faith" to CairnPillarFaith
        )
    }

    val layoutNodes = remember(rootPillars, childNodes, pillarFilter, viewMode) {
        val list = mutableListOf<OrbitalLayoutNode>()
        val visiblePillars = if (pillarFilter == "all") rootPillars else rootPillars.filter { it.id == pillarFilter }

        if (pillarFilter != "all" && visiblePillars.size == 1) {
            val focused = visiblePillars.first()
            val cColor = pillarColors[focused.id] ?: CairnPillarBody
            list.add(
                OrbitalLayoutNode(
                    id = focused.id,
                    label = focused.n,
                    emoji = focused.e,
                    kind = "pillar",
                    x = 0f,
                    y = 0f,
                    radius = 36f,
                    color = cColor,
                    nodeItem = focused
                )
            )
            val kids = childNodes.filter { it.p == focused.id }
            val step = (2.0 * PI) / max(1, kids.size)
            kids.forEachIndexed { idx, kid ->
                val ringDist = 150f + ((idx % 2) * 55f)
                val angle = idx * step - PI / 2.0
                val kx = (ringDist * cos(angle)).toFloat()
                val ky = (ringDist * sin(angle)).toFloat()
                list.add(
                    OrbitalLayoutNode(
                        id = kid.id,
                        label = kid.n,
                        emoji = kid.e,
                        kind = "skill",
                        x = kx,
                        y = ky,
                        radius = 22f + ((kid.masteryLevel ?: 5) * 0.9f),
                        color = cColor,
                        parentPos = Offset.Zero,
                        nodeItem = kid
                    )
                )
            }
        } else {
            list.add(
                OrbitalLayoutNode(
                    id = "sanctuary_core",
                    label = "Cairn",
                    emoji = "🌟",
                    kind = "center",
                    x = 0f,
                    y = 0f,
                    radius = 34f,
                    color = CairnPillarBody
                )
            )
            val pCount = max(1, visiblePillars.size)
            val pillarRingRadius = if (viewMode == "radial") 125f else 145f
            visiblePillars.forEachIndexed { pIdx, pillar ->
                val pAngle = (pIdx * (2.0 * PI) / pCount) - PI / 2.0
                val px = (pillarRingRadius * cos(pAngle)).toFloat()
                val py = (pillarRingRadius * sin(pAngle)).toFloat()
                val pColor = pillarColors[pillar.id] ?: CairnPillarBody
                list.add(
                    OrbitalLayoutNode(
                        id = pillar.id,
                        label = pillar.n,
                        emoji = pillar.e,
                        kind = "pillar",
                        x = px,
                        y = py,
                        radius = 28f,
                        color = pColor,
                        parentPos = Offset.Zero,
                        nodeItem = pillar
                    )
                )

                val kids = childNodes.filter { it.p == pillar.id }
                val spread = min(1.35, max(0.35, kids.size * 0.25))
                kids.forEachIndexed { kIdx, kid ->
                    val frac = if (kids.size <= 1) 0.0 else (kIdx.toDouble() / (kids.size - 1)) - 0.5
                    val kAngle = pAngle + frac * spread
                    val kRadius = if (viewMode == "radial") 245f else 260f + ((kIdx % 2) * 38f)
                    val kx = (kRadius * cos(kAngle)).toFloat()
                    val ky = (kRadius * sin(kAngle)).toFloat()
                    list.add(
                        OrbitalLayoutNode(
                            id = kid.id,
                            label = kid.n,
                            emoji = kid.e,
                            kind = "skill",
                            x = kx,
                            y = ky,
                            radius = 19f + ((kid.masteryLevel ?: 5) * 0.6f),
                            color = pColor,
                            parentPos = Offset(px, py),
                            nodeItem = kid
                        )
                    )
                }
            }
        }
        list
    }

    val selectedNode = remember(selectedNodeId, appState.nodes) {
        appState.nodes.firstOrNull { it.id == selectedNodeId }
    }

    SanctuarySectionCard(
        title = "ORBITAL MIND MAP & SKILL CONSTELLATION",
        actionLabel = if (viewMode != "tree") "Reset View" else null,
        onAction = if (viewMode != "tree") { { zoom = 1f; panOffset = Offset.Zero } } else null
    ) {
        Text(
            "Pinch to zoom, drag to pan, tap any node to inspect mastery & deadlines.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("canvas" to "2D Orbital Canvas", "radial" to "Radial View", "tree" to "Outline Tree").forEach { (id, label) ->
                FilterChip(selected = viewMode == id, onClick = { viewMode = id }, label = { Text(label, fontSize = 11.sp) })
            }
        }

        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilterChip(
                selected = pillarFilter == "all",
                onClick = { pillarFilter = "all"; panOffset = Offset.Zero; zoom = 1f },
                label = { Text("All Pillars", fontSize = 11.sp) }
            )
            rootPillars.forEach { pillar ->
                FilterChip(
                    selected = pillarFilter == pillar.id,
                    onClick = { pillarFilter = pillar.id; panOffset = Offset.Zero; zoom = 1f },
                    label = { Text("${pillar.e} ${pillar.n}", fontSize = 11.sp) }
                )
            }
        }

        if (viewMode == "tree") {
            val shownPillars = if (pillarFilter == "all") rootPillars else rootPillars.filter { it.id == pillarFilter }
            shownPillars.forEach { pillar ->
                val kids = childNodes.filter { it.p == pillar.id }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("${pillar.e} ${pillar.n}", fontWeight = FontWeight.Black)
                            OutlinedButton(
                                onClick = { onAddSkillForPillar(pillar.id) },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                            ) { Text("+ Sub-skill", fontSize = 10.sp) }
                        }
                        if (kids.isEmpty()) {
                            Text("No sub-skills yet.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        kids.forEach { skill ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedNodeId = skill.id },
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("${skill.e} ${skill.n}", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                                Text(
                                    "Lv ${skill.masteryLevel ?: 5}/10",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                                IconButton(onClick = { metadataEditTarget = skill }) {
                                    Icon(Icons.Default.Edit, contentDescription = "Edit Metadata", modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        } else {
            val bgColor = MaterialTheme.colorScheme.surfaceVariant
            val textColorInt = MaterialTheme.colorScheme.onSurface.toArgb()
            val ringColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(320.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(bgColor)
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(layoutNodes) {
                            detectTransformGestures { _, pan, gestureZoom, _ ->
                                zoom = (zoom * gestureZoom).coerceIn(0.45f, 2.5f)
                                panOffset += pan
                            }
                        }
                        .pointerInput(layoutNodes, zoom, panOffset) {
                            detectTapGestures { tapOffset ->
                                val cx = size.width / 2f + panOffset.x
                                val cy = size.height / 2f + panOffset.y
                                val hit = layoutNodes.lastOrNull { node ->
                                    val sx = cx + node.x * zoom
                                    val sy = cy + node.y * zoom
                                    hypot(tapOffset.x - sx, tapOffset.y - sy) <= (node.radius * zoom + 16f)
                                }
                                if (hit?.nodeItem != null) {
                                    selectedNodeId = hit.nodeItem.id
                                }
                            }
                        }
                ) {
                    val cx = size.width / 2f + panOffset.x
                    val cy = size.height / 2f + panOffset.y

                    listOf(95f, 175f, 265f).forEach { r ->
                        drawCircle(
                            color = ringColor,
                            radius = r * zoom,
                            center = Offset(cx, cy),
                            style = Stroke(width = 1.5f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f)))
                        )
                    }

                    layoutNodes.forEach { node ->
                        val pPos = node.parentPos
                        if (pPos != null) {
                            drawLine(
                                color = node.color.copy(alpha = 0.55f),
                                start = Offset(cx + pPos.x * zoom, cy + pPos.y * zoom),
                                end = Offset(cx + node.x * zoom, cy + node.y * zoom),
                                strokeWidth = max(1.5f, 2.5f * zoom)
                            )
                        }
                    }

                    val emojiPaint = Paint().apply {
                        textAlign = Paint.Align.CENTER
                        isAntiAlias = true
                    }
                    val labelPaint = Paint().apply {
                        textAlign = Paint.Align.CENTER
                        color = textColorInt
                        isAntiAlias = true
                        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    }

                    layoutNodes.forEach { node ->
                        val sx = cx + node.x * zoom
                        val sy = cy + node.y * zoom
                        val r = node.radius * zoom
                        val isSelected = selectedNodeId == node.id

                        drawCircle(
                            color = if (isSelected) node.color else node.color.copy(alpha = 0.24f),
                            radius = r,
                            center = Offset(sx, sy)
                        )
                        drawCircle(
                            color = if (isSelected) Color.White else node.color,
                            radius = r,
                            center = Offset(sx, sy),
                            style = Stroke(width = if (isSelected) 4f else 2f)
                        )

                        emojiPaint.textSize = (r * 0.85f).coerceIn(14f, 44f)
                        drawContext.canvas.nativeCanvas.drawText(
                            node.emoji,
                            sx,
                            sy + emojiPaint.textSize * 0.34f,
                            emojiPaint
                        )

                        labelPaint.textSize = (18f * zoom).coerceIn(13f, 26f)
                        drawContext.canvas.nativeCanvas.drawText(
                            node.label.take(14),
                            sx,
                            sy + r + labelPaint.textSize + 4f,
                            labelPaint
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)) {
                        Row {
                            IconButton(onClick = { zoom = (zoom - 0.2f).coerceAtLeast(0.45f) }) {
                                Icon(Icons.Default.ZoomOut, contentDescription = "Zoom Out", modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = { zoom = 1f; panOffset = Offset.Zero }) {
                                Icon(Icons.Default.Refresh, contentDescription = "Reset Map", modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = { zoom = (zoom + 0.2f).coerceAtMost(2.5f) }) {
                                Icon(Icons.Default.ZoomIn, contentDescription = "Zoom In", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }

        if (selectedNode != null) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("${selectedNode.e} ${selectedNode.n}", fontWeight = FontWeight.Black, style = MaterialTheme.typography.titleSmall)
                        OutlinedButton(
                            onClick = { metadataEditTarget = selectedNode },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                        ) { Text("Edit Motivation", fontSize = 11.sp) }
                    }
                    if (!selectedNode.whyLearn.isNullOrBlank()) {
                        Text("Why: ${selectedNode.whyLearn}", style = MaterialTheme.typography.bodySmall)
                    }
                    if (!selectedNode.targetDeadline.isNullOrBlank()) {
                        Text("Deadline: ${selectedNode.targetDeadline}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                    }
                    if (selectedNode.p != "0") {
                        var masteryDraft by remember(selectedNode.id, selectedNode.masteryLevel) {
                            mutableFloatStateOf((selectedNode.masteryLevel ?: 5).toFloat())
                        }
                        Text("Mastery Level: ${masteryDraft.roundToInt()} / 10", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        Slider(
                            value = masteryDraft,
                            onValueChange = { masteryDraft = it },
                            onValueChangeFinished = {
                                viewModel.updateNodeMasteryAndMeta(selectedNode.id, masteryDraft.roundToInt())
                            },
                            valueRange = 0f..10f,
                            steps = 9
                        )
                    }
                }
            }
        }
    }

    if (metadataEditTarget != null) {
        SkillMetadataDialog(
            node = metadataEditTarget!!,
            onDismiss = { metadataEditTarget = null },
            onSave = { lvl, why, benefits, deadline, anchor, emoji ->
                viewModel.updateNodeMasteryAndMeta(
                    nodeId = metadataEditTarget!!.id,
                    masteryLevel = lvl,
                    whyLearn = why,
                    lifeBenefits = benefits,
                    targetDeadline = deadline,
                    ifThenAnchor = anchor,
                    emoji = emoji,
                    updateMetaFields = true
                )
            }
        )
    }
}

@Composable
fun SkillMetadataDialog(
    node: NodeItem,
    onDismiss: () -> Unit,
    onSave: (mastery: Int, why: String, benefits: String, deadline: String, anchor: String, emoji: String) -> Unit
) {
    var mastery by remember { mutableFloatStateOf((node.masteryLevel ?: 5).toFloat()) }
    var emoji by remember { mutableStateOf(node.e) }
    var whyLearn by remember { mutableStateOf(node.whyLearn ?: "") }
    var lifeBenefits by remember { mutableStateOf(node.lifeBenefits ?: "") }
    var deadline by remember { mutableStateOf(node.targetDeadline ?: "") }
    var anchor by remember { mutableStateOf(node.ifThenAnchor ?: "") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(18.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("${node.e} ${node.n} — Depth & Mastery", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = emoji,
                        onValueChange = { emoji = it.take(4) },
                        label = { Text("Icon") },
                        singleLine = true,
                        modifier = Modifier.weight(0.3f)
                    )
                    OutlinedTextField(
                        value = deadline,
                        onValueChange = { deadline = it },
                        label = { Text("Target Deadline YYYY-MM-DD") },
                        singleLine = true,
                        modifier = Modifier.weight(0.7f)
                    )
                }
                Text("Mastery Level: ${mastery.roundToInt()} / 10", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Slider(value = mastery, onValueChange = { mastery = it }, valueRange = 0f..10f, steps = 9)
                OutlinedTextField(value = whyLearn, onValueChange = { whyLearn = it }, label = { Text("Why Learn") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = lifeBenefits, onValueChange = { lifeBenefits = it }, label = { Text("Life Benefits") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = anchor, onValueChange = { anchor = it }, label = { Text("If-Then Anchor Cue") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Cancel") }
                    Button(
                        onClick = {
                            onSave(mastery.roundToInt(), whyLearn, lifeBenefits, deadline, anchor, emoji)
                            onDismiss()
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("Save") }
                }
            }
        }
    }
}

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
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Quick Workout")
            }
            OutlinedButton(onClick = { showTemplateDialog = true }, modifier = Modifier.weight(1f)) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("New Routine")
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
                FilterChip(selected = workoutTab == id, onClick = { workoutTab = id }, label = { Text(label, fontSize = 11.sp) })
            }
        }

        val balanceReport = remember(appState.workoutSessions) {
            WorkoutScienceEngine.evaluateWeeklyMuscleBalance(appState.workoutSessions)
        }

        when (workoutTab) {
            "heatmap" -> {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (balanceReport.meetsWhoStrengthGuideline) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("WEEKLY STRENGTH BALANCE (7D)", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.primary)
                        Text(balanceReport.whoSummary, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                        val ratioStr = balanceReport.pushPullRatio?.let { " • Ratio ${it}:1" } ?: ""
                        Text(
                            "Push:Pull (${balanceReport.pushSets}:${balanceReport.pullSets}$ratioStr) — ${balanceReport.pushPullGuidance}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Text("MUSCLE STIMULUS ZONES (SCHOENFELD 2017)", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Black)
                val primaryColor = MaterialTheme.colorScheme.primary
                val trackColor = MaterialTheme.colorScheme.surfaceVariant
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    balanceReport.groups.forEach { g ->
                        val ratio = (g.weeklySets.toFloat() / 20f).coerceIn(0f, 1f)
                        val barColor = when (g.stimulusZone) {
                            WeeklyStimulusZone.OPTIMAL_10_20 -> CairnStatusPass
                            WeeklyStimulusZone.HIGH_20_PLUS -> CairnStatusWarn
                            else -> primaryColor
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(g.label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                Text("${g.weeklySets} sets • ${g.zoneLabel}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Canvas(modifier = Modifier.fillMaxWidth().height(10.dp)) {
                                drawRoundRect(color = trackColor, size = size)
                                if (ratio > 0f) {
                                    drawRoundRect(color = barColor, size = size.copy(width = size.width * ratio))
                                }
                            }
                        }
                    }
                }
                Text("ALL-TIME PATTERN REPS", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Black)
                val maxReps = max(1, patternVolumes.values.maxOrNull() ?: 1)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    patternVolumes.forEach { (pat, reps) ->
                        val ratio = (reps.toFloat() / maxReps).coerceIn(0f, 1f)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(pat.uppercase(), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.width(68.dp))
                            Canvas(modifier = Modifier.weight(1f).height(14.dp)) {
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
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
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
                    OutlinedButton(onClick = { showCustomExerciseDialog = true }) { Text("+ Custom") }
                }
                Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("all", "push", "pull", "legs", "core", "cardio", "mobility").forEach { pat ->
                        FilterChip(selected = patternFilter == pat, onClick = { patternFilter = pat }, label = { Text(pat.uppercase(), fontSize = 10.sp) })
                    }
                }
                val filtered = appState.exerciseLibrary.filter { ex ->
                    (patternFilter == "all" || ex.pattern == patternFilter) &&
                        (exerciseQuery.isBlank() || ex.name.contains(exerciseQuery, true) || ex.primaryMuscle.contains(exerciseQuery, true))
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
                modifier = Modifier.fillMaxWidth().padding(18.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("💪 Live Interval Workout Player", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black)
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
                                fontWeight = FontWeight.Black,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text("${remainingSeconds}s", fontSize = 28.sp, fontWeight = FontWeight.Black)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Button(onClick = { timerRunning = !timerRunning }) {
                                Icon(if (timerRunning) Icons.Default.Pause else Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(if (timerRunning) "Pause" else "Pacer")
                            }
                            OutlinedButton(onClick = {
                                phase = when (phase) {
                                    "prep" -> "work"
                                    "work" -> "rest"
                                    else -> "work"
                                }
                                remainingSeconds = if (phase == "rest") restDefault else 45
                            }) { Text("Skip") }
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
                                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                                    ) { Text("-") }
                                    Text("${st.reps}r", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
                                    OutlinedButton(
                                        onClick = {
                                            val updatedSets = log.sets.toMutableList()
                                            updatedSets[setIdx] = st.copy(reps = st.reps + 1)
                                            exerciseLogs[exIdx] = log.copy(sets = updatedSets)
                                        },
                                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                                    ) { Text("+") }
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
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Cancel") }
                    Button(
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
    var name by remember { mutableStateOf("") }
    var pattern by remember { mutableStateOf("push") }
    var muscle by remember { mutableStateOf("Chest & Triceps") }
    var equipment by remember { mutableStateOf("Bodyweight") }
    var setsStr by remember { mutableStateOf("3") }
    var repsStr by remember { mutableStateOf("10") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface) {
            Column(modifier = Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Add Custom Exercise", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Exercise Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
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
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Cancel") }
                    Button(
                        onClick = {
                            if (name.isNotBlank()) {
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
    var name by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var minsStr by remember { mutableStateOf("30") }
    val selectedIds = remember { mutableStateListOf<String>() }

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(18.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Create Workout Routine", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Routine Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = minsStr, onValueChange = { minsStr = it.filter(Char::isDigit) }, label = { Text("Estimated Minutes") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Text("Select Exercises", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                exercises.take(15).forEach { ex ->
                    val checked = ex.id in selectedIds
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().clickable {
                            if (checked) selectedIds.remove(ex.id) else selectedIds.add(ex.id)
                        }
                    ) {
                        Checkbox(checked = checked, onCheckedChange = {
                            if (it) selectedIds.add(ex.id) else selectedIds.remove(ex.id)
                        })
                        Text("${ex.icon} ${ex.name} (${ex.pattern})", style = MaterialTheme.typography.bodySmall)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Cancel") }
                    Button(
                        onClick = {
                            if (name.isNotBlank() && selectedIds.isNotEmpty()) {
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
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("Create") }
                }
            }
        }
    }
}
