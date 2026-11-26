package com.selfcarehero.nativeapp.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.selfcarehero.nativeapp.domain.AnalyticsAndReviewEngine
import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.BookResourceItem
import com.selfcarehero.nativeapp.domain.CalibrationStatus
import com.selfcarehero.nativeapp.domain.DateTimeUtils
import com.selfcarehero.nativeapp.domain.FeynmanEngine
import com.selfcarehero.nativeapp.domain.FeynmanPromptModeId
import com.selfcarehero.nativeapp.domain.MeasurableTarget
import com.selfcarehero.nativeapp.domain.NodeItem
import com.selfcarehero.nativeapp.domain.RelationshipEngine
import com.selfcarehero.nativeapp.domain.RoadmapGoal
import com.selfcarehero.nativeapp.domain.SpacedRepetitionEngine
import com.selfcarehero.nativeapp.domain.TransformationDomain
import com.selfcarehero.nativeapp.domain.XpAndStreakEngine
import com.selfcarehero.nativeapp.ui.GrowthHub
import com.selfcarehero.nativeapp.ui.SanctuaryViewModel
import com.selfcarehero.nativeapp.ui.theme.CairnStatusPass
import com.selfcarehero.nativeapp.ui.theme.CairnStatusWarn
import java.time.YearMonth
import kotlin.math.max
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GrowthScreen(
    viewModel: SanctuaryViewModel,
    modifier: Modifier = Modifier
) {
    val appState by viewModel.appState.collectAsState()
    val selectedHub by viewModel.selectedGrowthHub.collectAsState()
    val today = remember { DateTimeUtils.todayStr() }
    val prog = remember(appState.ev) { XpAndStreakEngine.computeProgression(appState.ev) }
    val radar = remember(appState) { AnalyticsAndReviewEngine.computeMultiAxisPillarRadar(appState, days = 30) }

    var showWellbeingModal by remember { mutableStateOf(false) }
    var showImpactModal by remember { mutableStateOf(false) }
    var skillEditorTarget by remember { mutableStateOf<Pair<NodeItem?, String>?>(null) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Growth Lab Equilibrium & Companion Strip
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    "${radar.overallSymmetryScore}%",
                                    fontWeight = FontWeight.Black,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                            Column {
                                Text("Growth Lab • Equilibrium", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
                                Text(
                                    "Lvl ${prog.level} • ${appState.dailyThreeStreak.cur}d streak • ${appState.coins} 🪙",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    // Companion Hubs: Digital Wellbeing & Daily Impact / Relationships
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { showWellbeingModal = true },
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            Text("📱 Wellbeing (${appState.screenTimeSessions.size})", fontSize = 11.sp, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { showImpactModal = true },
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            Text("🤝 Impact (${appState.relationshipContacts.size})", fontSize = 11.sp, maxLines = 1)
                        }
                    }
                }
            }
        }

        // 2. Direct 2/5-Col Grid of All 11 Hubs (Zero Nested Discovery)
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("GROWTH LAB HUBS", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Black)
                        Text("${GrowthHub.entries.size} Hubs Direct", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        GrowthHub.entries.forEach { hub ->
                            val isSelected = selectedHub == hub
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(
                                    1.dp,
                                    if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                                ),
                                modifier = Modifier
                                    .clickable { viewModel.selectGrowthHub(hub) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Text(hub.emoji, fontSize = 14.sp)
                                    Text(
                                        hub.label,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. Active Hub Body
        item {
            when (selectedHub) {
                GrowthHub.DOMAINS -> DomainsSkillsHubSection(
                    appState = appState,
                    today = today,
                    viewModel = viewModel,
                    onEditNode = { node, parentId -> skillEditorTarget = node to parentId }
                )
                GrowthHub.SYSTEMS -> LifeSystemsHubSection(
                    appState = appState,
                    today = today,
                    viewModel = viewModel
                )
                GrowthHub.THINGS_LEARNED -> ThingsLearnedSm2HubSection(appState = appState, today = today, viewModel = viewModel)
                GrowthHub.ROADMAP -> RoadmapHubSection(appState = appState, viewModel = viewModel)
                GrowthHub.MINDMAP -> MindMapOrbitalCanvasSection(
                    appState = appState,
                    viewModel = viewModel,
                    onAddSkillForPillar = { pillarId -> skillEditorTarget = null to pillarId }
                )
                GrowthHub.BODY -> CalisthenicsWorkoutHubSection(appState = appState, viewModel = viewModel)
                GrowthHub.STUDIO -> TransformationStudioHubSection(appState = appState, viewModel = viewModel)
                GrowthHub.LAB -> ProgressionLabHubSection(appState = appState, viewModel = viewModel)
                GrowthHub.RECALL -> FeynmanRecallHubSection(appState = appState, viewModel = viewModel)
                GrowthHub.LIBRARY -> LibraryBooksAndVideosHubSection(appState = appState, viewModel = viewModel)
                GrowthHub.EXPLORATION -> ExplorationsHubSection(appState = appState, viewModel = viewModel)
                GrowthHub.COMPOUNDING -> CompoundingHubSection(appState = appState, viewModel = viewModel)
            }
        }
    }

    if (skillEditorTarget != null) {
        val (node, parentId) = skillEditorTarget!!
        PillarOrSkillDialog(
            initial = node,
            defaultParentId = parentId,
            pillars = appState.nodes.filter { it.p == "0" },
            onDismiss = { skillEditorTarget = null },
            onSave = { updated -> viewModel.upsertNodeItem(updated) }
        )
    }

    if (showWellbeingModal) {
        DigitalWellbeingModal(
            appState = appState,
            onDismiss = { showWellbeingModal = false },
            onAddApp = { name, ceiling, risk -> viewModel.addScreenTimeApp(name, ceiling, risk) },
            onLogSession = { appName, mins, intentional -> viewModel.logScreenTimeSession(appName, mins, intentional) }
        )
    }

    if (showImpactModal) {
        ImpactAndRelationshipsModal(
            appState = appState,
            onDismiss = { showImpactModal = false },
            onAddContact = { name, type, cadence, ch -> viewModel.addRelationshipContact(name, type, cadence, ch) },
            onCheckIn = { id -> viewModel.checkInRelationshipContact(id) },
            onLogDeed = { title, target -> viewModel.logImpactOrGoodDeed(title, target) }
        )
    }
}

// === HUB 1: DOMAINS & PILLAR SKILLS TREE ===
@Composable
private fun DomainsSkillsHubSection(
    appState: AppState,
    today: String,
    viewModel: SanctuaryViewModel,
    onEditNode: (NodeItem?, String) -> Unit
) {
    var showArchived by remember { mutableStateOf(false) }
    val expandedPillars = remember { mutableStateOf(setOf("learn", "build", "body", "mind")) }

    val pillars = remember(appState.nodes, showArchived) {
        appState.nodes.filter { it.p == "0" && (showArchived || it.isArchived != true) }
    }

    SanctuarySectionCard(
        title = "DOMAINS, PILLARS & SKILL TREE",
        actionLabel = "+ New Pillar",
        onAction = { onEditNode(null, "0") }
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Expand any domain to track sub-skills, mastery, deadlines & habits.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
            FilterChip(
                selected = showArchived,
                onClick = { showArchived = !showArchived },
                label = { Text(if (showArchived) "Hide Archived" else "Archived", fontSize = 10.sp) }
            )
        }

        pillars.forEach { pillar ->
            val children = appState.nodes.filter { it.p == pillar.id && (showArchived || it.isArchived != true) }
            val isExpanded = pillar.id in expandedPillars.value
            val doneCount = children.count { kid -> appState.ev.any { it.n == kid.id && it.d == today } }

            Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                expandedPillars.value = if (isExpanded) expandedPillars.value - pillar.id else expandedPillars.value + pillar.id
                            },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${pillar.e} ${pillar.n}", fontWeight = FontWeight.Black)
                            Text(
                                "${children.size} items • $doneCount logged today",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row {
                            IconButton(onClick = { onEditNode(null, pillar.id) }) {
                                Icon(Icons.Default.Add, contentDescription = "Add Skill", modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = { onEditNode(pillar, "0") }) {
                                Icon(Icons.Default.Edit, contentDescription = "Edit Pillar", modifier = Modifier.size(18.dp))
                            }
                        }
                    }

                    if (isExpanded) {
                        if (children.isEmpty()) {
                            Text("No items inside this domain yet.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        children.forEach { kid ->
                            val isDone = appState.ev.any { it.n == kid.id && it.d == today }
                            Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surface) {
                                Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier.weight(1f).clickable { viewModel.toggleHabit(kid.id) }
                                        ) {
                                            Checkbox(checked = isDone, onCheckedChange = { viewModel.toggleHabit(kid.id) })
                                            Column {
                                                Text(
                                                    "${kid.e} ${kid.n}",
                                                    fontWeight = FontWeight.Bold,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    textDecoration = if (isDone) TextDecoration.LineThrough else null
                                                )
                                                Text(
                                                    "${kid.nature} • Lv ${kid.masteryLevel ?: 5}/10${kid.targetDeadline?.let { " • Due $it" } ?: ""}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        Row {
                                            IconButton(onClick = { onEditNode(kid, pillar.id) }) {
                                                Icon(Icons.Default.Edit, contentDescription = "Edit", modifier = Modifier.size(18.dp))
                                            }
                                            IconButton(
                                                onClick = { viewModel.archiveNodeItem(kid.id, kid.isArchived != true) }
                                            ) {
                                                Icon(Icons.Default.Delete, contentDescription = "Archive", modifier = Modifier.size(18.dp))
                                            }
                                        }
                                    }
                                    if (!kid.whyLearn.isNullOrBlank()) {
                                        Text("Why: ${kid.whyLearn}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PillarOrSkillDialog(
    initial: NodeItem?,
    defaultParentId: String,
    pillars: List<NodeItem>,
    onDismiss: () -> Unit,
    onSave: (NodeItem) -> Unit
) {
    var name by remember { mutableStateOf(initial?.n ?: "") }
    var emoji by remember { mutableStateOf(initial?.e ?: "🌱") }
    var parentId by remember { mutableStateOf(initial?.p ?: defaultParentId) }
    var nature by remember { mutableStateOf(initial?.nature ?: if (parentId == "0") "habit" else "skill") }
    var whyLearn by remember { mutableStateOf(initial?.whyLearn ?: "") }
    var lifeBenefits by remember { mutableStateOf(initial?.lifeBenefits ?: "") }
    var deadline by remember { mutableStateOf(initial?.targetDeadline ?: "") }
    var anchor by remember { mutableStateOf(initial?.ifThenAnchor ?: "") }
    var mastery by remember { mutableFloatStateOf((initial?.masteryLevel ?: 5).toFloat()) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(18.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    if (initial == null) (if (parentId == "0") "New Domain Pillar" else "New Skill / Habit") else "Edit ${initial.n}",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Black
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = emoji, onValueChange = { emoji = it.take(4) }, label = { Text("Emoji") }, singleLine = true, modifier = Modifier.weight(0.28f))
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.weight(0.72f))
                }
                if (parentId != "0") {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("skill", "habit", "technique", "concept", "course").forEach { nt ->
                            FilterChip(selected = nature == nt, onClick = { nature = nt }, label = { Text(nt, fontSize = 11.sp) })
                        }
                    }
                    Text("Mastery Level: ${mastery.roundToInt()} / 10", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    Slider(value = mastery, onValueChange = { mastery = it }, valueRange = 0f..10f, steps = 9)
                    OutlinedTextField(value = whyLearn, onValueChange = { whyLearn = it }, label = { Text("Why Learn") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = lifeBenefits, onValueChange = { lifeBenefits = it }, label = { Text("Life Benefits") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = deadline, onValueChange = { deadline = it }, label = { Text("Target Deadline YYYY-MM-DD") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = anchor, onValueChange = { anchor = it }, label = { Text("If-Then Anchor") }, modifier = Modifier.fillMaxWidth())
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Cancel") }
                    Button(
                        onClick = {
                            if (name.isNotBlank()) {
                                val next = (initial ?: NodeItem(
                                    id = "node_${System.currentTimeMillis()}",
                                    p = parentId,
                                    isCustom = true
                                )).copy(
                                    p = parentId,
                                    e = emoji.ifBlank { "✨" },
                                    n = name.trim(),
                                    nature = nature,
                                    masteryLevel = mastery.roundToInt(),
                                    whyLearn = whyLearn.trim().takeIf { it.isNotEmpty() },
                                    lifeBenefits = lifeBenefits.trim().takeIf { it.isNotEmpty() },
                                    targetDeadline = deadline.trim().takeIf { it.isNotEmpty() },
                                    ifThenAnchor = anchor.trim().takeIf { it.isNotEmpty() }
                                )
                                onSave(next)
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

// === HUB 2: THINGS I LEARNED (SM-2 SPACED REPETITION) ===
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ThingsLearnedSm2HubSection(
    appState: AppState,
    today: String,
    viewModel: SanctuaryViewModel
) {
    val items = appState.learnedItems.orEmpty()
    val dueItems = remember(items, today) { SpacedRepetitionEngine.getDueLearnedItems(items, today) }
    var revealMap by remember { mutableStateOf(emptySet<String>()) }
    var showAddDialog by remember { mutableStateOf(false) }

    SanctuarySectionCard(
        title = "THINGS I LEARNED (SM-2 ACTIVE RECALL)",
        actionLabel = "+ Add Card",
        onAction = { showAddDialog = true }
    ) {
        Text(
            "${dueItems.size} due now • ${items.size} total crystallized insights",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (items.isEmpty()) {
            Text("Tap + Add Card to build your personal spaced-repetition vault.", style = MaterialTheme.typography.bodySmall)
        }
        items.forEach { card ->
            val isDue = SpacedRepetitionEngine.isLearnedItemDue(card, today)
            val meta = SpacedRepetitionEngine.getMasteryMetadata(card.masteryLevel)
            val revealed = card.id in revealMap
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = if (isDue) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("${card.emoji ?: meta.icon} ${card.title}", fontWeight = FontWeight.Black, modifier = Modifier.weight(1f))
                        Text(
                            if (isDue) "DUE NOW" else "Next: ${card.nextReviewDate}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isDue) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (!card.recallPrompt.isNullOrBlank()) {
                        Text("Q: ${card.recallPrompt}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                    }
                    if (revealed || card.recallPrompt.isNullOrBlank()) {
                        Text(card.takeaway, style = MaterialTheme.typography.bodySmall)
                        if (!card.recallAnswer.isNullOrBlank()) {
                            Text("Answer: ${card.recallAnswer}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                    } else {
                        OutlinedButton(onClick = { revealMap = revealMap + card.id }) { Text("Reveal Answer") }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf(0 to "Again (0)", 3 to "Hard (3)", 4 to "Good (4)", 5 to "Easy (5)").forEach { (grade, label) ->
                            FilterChip(
                                selected = false,
                                onClick = { viewModel.reviewLearnedItem(card.id, grade) },
                                label = { Text(label, fontSize = 10.sp) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddLearnedCardDialog(
            onDismiss = { showAddDialog = false },
            onSave = { title, takeaway, prompt, answer ->
                viewModel.addLearnedItem(title, takeaway, "learn", "Knowledge", prompt, answer)
            }
        )
    }
}

@Composable
private fun AddLearnedCardDialog(
    onDismiss: () -> Unit,
    onSave: (title: String, takeaway: String, prompt: String, answer: String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var takeaway by remember { mutableStateOf("") }
    var prompt by remember { mutableStateOf("") }
    var answer by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface) {
            Column(modifier = Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("New SM-2 Knowledge Card", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Concept / Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = takeaway, onValueChange = { takeaway = it }, label = { Text("Core Takeaway") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = prompt, onValueChange = { prompt = it }, label = { Text("Recall Question (optional)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = answer, onValueChange = { answer = it }, label = { Text("Recall Answer (optional)") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Cancel") }
                    Button(
                        onClick = {
                            if (title.isNotBlank() && takeaway.isNotBlank()) {
                                onSave(title, takeaway, prompt, answer)
                                onDismiss()
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("Save Card") }
                }
            }
        }
    }
}

// === HUB 3: ROADMAP (LIST + CALENDAR) ===
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RoadmapHubSection(
    appState: AppState,
    viewModel: SanctuaryViewModel
) {
    var viewMode by rememberSaveable { mutableStateOf("list") } // list | calendar
    var showGoalDialog by remember { mutableStateOf(false) }
    var stepTargetGoalId by remember { mutableStateOf<String?>(null) }
    var newStepTitle by remember { mutableStateOf("") }
    var newStepDate by remember { mutableStateOf("") }

    SanctuarySectionCard(
        title = "FUTURE LEARNING ROADMAP",
        actionLabel = "+ Goal",
        onAction = { showGoalDialog = true }
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilterChip(selected = viewMode == "list", onClick = { viewMode = "list" }, label = { Text("Goals List", fontSize = 11.sp) })
            FilterChip(selected = viewMode == "calendar", onClick = { viewMode = "calendar" }, label = { Text("Calendar Grid", fontSize = 11.sp) })
        }

        if (viewMode == "calendar") {
            val ym = remember { YearMonth.now() }
            val scheduledDates = remember(appState.roadmapGoals, appState.roadmapSteps) {
                (appState.roadmapGoals.mapNotNull { it.targetCompletionDate } + appState.roadmapSteps.mapNotNull { it.plannedDate }).toSet()
            }
            Text("${ym.month.name} ${ym.year} Milestones", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
            val daysInMonth = ym.lengthOfMonth()
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                (1..daysInMonth).chunked(7).forEach { week ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        week.forEach { d ->
                            val dStr = ym.atDay(d).toString()
                            val hasMilestone = dStr in scheduledDates
                            Surface(
                                modifier = Modifier.weight(1f).height(34.dp),
                                shape = RoundedCornerShape(8.dp),
                                color = if (hasMilestone) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        if (hasMilestone) "$d•" else "$d",
                                        fontSize = 11.sp,
                                        fontWeight = if (hasMilestone) FontWeight.Black else FontWeight.Normal
                                    )
                                }
                            }
                        }
                        repeat(7 - week.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        } else {
            if (appState.roadmapGoals.isEmpty()) {
                Text("No roadmap goals yet. Tap + Goal to map your next arc.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            appState.roadmapGoals.forEach { goal ->
                val steps = appState.roadmapSteps.filter { it.goalId == goal.id }.sortedBy { it.order }
                val doneCount = steps.count { it.isCompleted }
                Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                    Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("🧭 ${goal.title}", fontWeight = FontWeight.Black)
                                Text(
                                    "${goal.priority.uppercase()} • ${goal.status.uppercase()} • $doneCount/${steps.size} steps${goal.targetCompletionDate?.let { " • Due $it" } ?: ""}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { viewModel.deleteRoadmapGoal(goal.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete Goal", modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.error)
                            }
                        }
                        if (goal.description.isNotBlank()) {
                            Text(goal.description, style = MaterialTheme.typography.bodySmall)
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            listOf("planned", "in_progress", "paused", "completed").forEach { st ->
                                FilterChip(
                                    selected = goal.status == st,
                                    onClick = { viewModel.updateRoadmapGoalStatus(goal.id, st) },
                                    label = { Text(st.replace('_', ' '), fontSize = 10.sp) }
                                )
                            }
                        }
                        steps.forEach { st ->
                            Row(
                                modifier = Modifier.fillMaxWidth().clickable { viewModel.toggleRoadmapStep(st.id) },
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Checkbox(checked = st.isCompleted, onCheckedChange = { viewModel.toggleRoadmapStep(st.id) })
                                    Text(
                                        st.title,
                                        style = MaterialTheme.typography.bodySmall,
                                        textDecoration = if (st.isCompleted) TextDecoration.LineThrough else null
                                    )
                                }
                                IconButton(onClick = { viewModel.deleteRoadmapStep(st.id) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Remove Step", modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                        if (stepTargetGoalId == goal.id) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                OutlinedTextField(
                                    value = newStepTitle,
                                    onValueChange = { newStepTitle = it },
                                    label = { Text("Step Title") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                Button(onClick = {
                                    if (newStepTitle.isNotBlank()) {
                                        viewModel.addRoadmapStep(goal.id, newStepTitle, newStepDate.takeIf { it.isNotBlank() })
                                        newStepTitle = ""
                                        newStepDate = ""
                                        stepTargetGoalId = null
                                    }
                                }) { Text("Add") }
                            }
                        } else {
                            OutlinedButton(onClick = { stepTargetGoalId = goal.id }) { Text("+ Add Step") }
                        }
                    }
                }
            }
        }
    }

    if (showGoalDialog) {
        var title by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        var deadline by remember { mutableStateOf("") }
        var priority by remember { mutableStateOf("high") }
        Dialog(onDismissRequest = { showGoalDialog = false }) {
            Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface) {
                Column(modifier = Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("New Roadmap Goal", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Goal Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description / Outcome") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = deadline, onValueChange = { deadline = it }, label = { Text("Target Date YYYY-MM-DD") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("low", "medium", "high").forEach { p ->
                            FilterChip(selected = priority == p, onClick = { priority = p }, label = { Text(p.uppercase(), fontSize = 10.sp) })
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = { showGoalDialog = false }, modifier = Modifier.weight(1f)) { Text("Cancel") }
                        Button(
                            onClick = {
                                if (title.isNotBlank()) {
                                    val now = System.currentTimeMillis()
                                    viewModel.saveRoadmapGoal(
                                        RoadmapGoal(
                                            id = "rg_$now",
                                            title = title.trim(),
                                            description = desc.trim(),
                                            targetCompletionDate = deadline.trim().takeIf { it.isNotEmpty() },
                                            priority = priority,
                                            status = "planned",
                                            createdAt = now,
                                            updatedAt = now
                                        )
                                    )
                                    showGoalDialog = false
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("Create") }
                    }
                }
            }
        }
    }
}

// === HUB 6: TRANSFORMATION STUDIO (14 CANONICAL DOMAINS + CYCLES) ===
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TransformationStudioHubSection(
    appState: AppState,
    viewModel: SanctuaryViewModel
) {
    val domains = remember(appState.connectedDomains) {
        val existing = appState.connectedDomains.orEmpty()
        if (existing.isNotEmpty()) existing
        else RelationshipEngine.CANONICAL_DOMAIN_SEEDS.map { cfg ->
            TransformationDomain(
                id = "dom_${cfg.key}",
                key = cfg.key,
                name = cfg.name,
                icon = cfg.icon,
                color = cfg.color,
                accentHex = cfg.accentHex,
                vision = cfg.vision,
                desiredOutcome = cfg.desiredOutcome,
                whyItMatters = cfg.whyItMatters
            )
        }
    }

    var editingDomain by remember { mutableStateOf<TransformationDomain?>(null) }
    var showCycleDialog by remember { mutableStateOf(false) }

    SanctuarySectionCard(
        title = "TRANSFORMATION STUDIO (14 DOMAINS)",
        actionLabel = "Start Cycle",
        onAction = { showCycleDialog = true }
    ) {
        val activeCycles = appState.transformationCycles.orEmpty().filter { it.status == "active" }
        activeCycles.forEach { cyc ->
            Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("✨ Active ${cyc.customDays ?: 30}-Day Transformation Cycle", fontWeight = FontWeight.Black)
                        Text("${cyc.startDate} -> ${cyc.endDate} • ${cyc.domainIds.size} focus domains", style = MaterialTheme.typography.labelSmall)
                    }
                    Button(
                        onClick = { viewModel.completeTransformationCycle(cyc.id, "Completed with momentum") },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) { Text("Complete", fontSize = 11.sp) }
                }
            }
        }

        domains.forEach { domain ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth().clickable { editingDomain = domain }
            ) {
                Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${domain.icon} ${domain.name}", fontWeight = FontWeight.Bold)
                        Text(domain.vision, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                    Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.surface) {
                        Text(
                            domain.baseline.status.replace('_', ' '),
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }

    if (editingDomain != null) {
        val d = editingDomain!!
        var vision by remember { mutableStateOf(d.vision) }
        var outcome by remember { mutableStateOf(d.desiredOutcome) }
        var status by remember { mutableStateOf(d.baseline.status) }
        var notes by remember { mutableStateOf(d.baseline.qualitativeNotes ?: "") }
        Dialog(onDismissRequest = { editingDomain = null }) {
            Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface) {
                Column(modifier = Modifier.fillMaxWidth().padding(18.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("${d.icon} ${d.name}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("not_measured", "measured").forEach { st ->
                            FilterChip(selected = status == st, onClick = { status = st }, label = { Text(st.replace('_', ' '), fontSize = 11.sp) })
                        }
                    }
                    OutlinedTextField(value = vision, onValueChange = { vision = it }, label = { Text("Vision") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = outcome, onValueChange = { outcome = it }, label = { Text("Desired Outcome") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Baseline Notes") }, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = { editingDomain = null }, modifier = Modifier.weight(1f)) { Text("Cancel") }
                        Button(
                            onClick = {
                                viewModel.updateTransformationDomain(
                                    d.copy(
                                        vision = vision,
                                        desiredOutcome = outcome,
                                        baseline = d.baseline.copy(status = status, qualitativeNotes = notes, lastAssessedDate = DateTimeUtils.todayStr()),
                                        updatedAt = System.currentTimeMillis()
                                    )
                                )
                                editingDomain = null
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("Save") }
                    }
                }
            }
        }
    }

    if (showCycleDialog) {
        var days by rememberSaveable { mutableIntStateOf(30) }
        var chosenIds by remember { mutableStateOf(domains.take(3).map { it.id }.toSet()) }
        Dialog(onDismissRequest = { showCycleDialog = false }) {
            Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface) {
                Column(modifier = Modifier.fillMaxWidth().padding(18.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Launch Transformation Cycle", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(7, 30, 60, 90).forEach { d ->
                            FilterChip(selected = days == d, onClick = { days = d }, label = { Text("${d}d") })
                        }
                    }
                    domains.forEach { dom ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth().clickable {
                                chosenIds = if (dom.id in chosenIds) chosenIds - dom.id else chosenIds + dom.id
                            }
                        ) {
                            Checkbox(checked = dom.id in chosenIds, onCheckedChange = {
                                chosenIds = if (it) chosenIds + dom.id else chosenIds - dom.id
                            })
                            Text("${dom.icon} ${dom.name}", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = { showCycleDialog = false }, modifier = Modifier.weight(1f)) { Text("Cancel") }
                        Button(
                            onClick = {
                                if (chosenIds.isNotEmpty()) {
                                    viewModel.startTransformationCycle(chosenIds.toList(), days)
                                    showCycleDialog = false
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("Start") }
                    }
                }
            }
        }
    }
}

// === HUB 7: PROGRESSION LAB ===
@Composable
private fun ProgressionLabHubSection(
    appState: AppState,
    viewModel: SanctuaryViewModel
) {
    var showCreateDialog by remember { mutableStateOf(false) }
    var logTarget by remember { mutableStateOf<MeasurableTarget?>(null) }

    SanctuarySectionCard(
        title = "PROGRESSION LAB (MEASURABLE TARGETS)",
        actionLabel = "+ Target",
        onAction = { showCreateDialog = true }
    ) {
        if (appState.measurableTargets.isEmpty()) {
            Text("No measurable targets yet. Track pages, hours, reps, or streaks.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        appState.measurableTargets.forEach { t ->
            val pct = (t.currentProgress / max(1.0, t.targetValue)).toFloat().coerceIn(0f, 1f)
            Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${t.icon} ${t.title}", fontWeight = FontWeight.Bold)
                            Text("${t.currentProgress.roundToInt()} / ${t.targetValue.roundToInt()} ${t.unit} (${(pct * 100).roundToInt()}%)", style = MaterialTheme.typography.labelSmall)
                        }
                        Button(onClick = { logTarget = t }, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)) {
                            Text("+ Log", fontSize = 11.sp)
                        }
                    }
                    LinearProgressIndicator(progress = { pct }, modifier = Modifier.fillMaxWidth().height(7.dp))
                }
            }
        }

        if (appState.activityRecords.isNotEmpty()) {
            HorizontalDivider()
            Text("RECENT ACTIVITY LOGS", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Black)
            appState.activityRecords.take(5).forEach { act ->
                Text("• ${act.date}: ${act.title}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }

    if (showCreateDialog) {
        var title by remember { mutableStateOf("") }
        var unit by remember { mutableStateOf("hours") }
        var valStr by remember { mutableStateOf("20") }
        Dialog(onDismissRequest = { showCreateDialog = false }) {
            Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface) {
                Column(modifier = Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("New Progression Target", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Target Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = unit, onValueChange = { unit = it }, label = { Text("Unit (hours, pages, reps)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = valStr, onValueChange = { valStr = it }, label = { Text("Target Value") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = { showCreateDialog = false }, modifier = Modifier.weight(1f)) { Text("Cancel") }
                        Button(
                            onClick = {
                                if (title.isNotBlank()) {
                                    viewModel.addMeasurableTarget(title, "growth", unit.ifBlank { "units" }, valStr.toDoubleOrNull() ?: 10.0)
                                    showCreateDialog = false
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("Create") }
                    }
                }
            }
        }
    }

    if (logTarget != null) {
        val target = logTarget!!
        var deltaStr by remember { mutableStateOf("1") }
        var note by remember { mutableStateOf("") }
        Dialog(onDismissRequest = { logTarget = null }) {
            Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface) {
                Column(modifier = Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Log Progress: ${target.title}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
                    OutlinedTextField(value = deltaStr, onValueChange = { deltaStr = it }, label = { Text("Amount (${target.unit})") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Note (optional)") }, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = { logTarget = null }, modifier = Modifier.weight(1f)) { Text("Cancel") }
                        Button(
                            onClick = {
                                val delta = deltaStr.toDoubleOrNull() ?: 1.0
                                viewModel.logMeasurableTargetProgress(target.id, delta, note.takeIf { it.isNotBlank() })
                                logTarget = null
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("Save") }
                    }
                }
            }
        }
    }
}

// === HUB 8: FEYNMAN RECALL ===
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FeynmanRecallHubSection(
    appState: AppState,
    viewModel: SanctuaryViewModel
) {
    val today = DateTimeUtils.todayStr()
    var showAddDialog by remember { mutableStateOf(false) }
    var interleaveDeck by rememberSaveable { mutableStateOf(true) }
    var showMoreModes by rememberSaveable { mutableStateOf(false) }
    var useCustomTopic by remember { mutableStateOf(false) }
    var customTopicTitle by remember { mutableStateOf("") }
    var customTopicRef by remember { mutableStateOf("") }
    var selectedTopicId by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedModeId by rememberSaveable { mutableStateOf(FeynmanPromptModeId.DEFINITION.id) }
    var confidence by remember { mutableStateOf<Int?>(null) }
    var draftAnswer by remember { mutableStateOf("") }
    var revealed by remember { mutableStateOf(false) }
    var difficulty by remember { mutableStateOf<String?>("ok") }

    val rawDeck = remember(appState.learnedItems, appState.learnStack, appState.recallAttempts, today) {
        FeynmanEngine.buildFeynmanTopicDeck(
            learnedItems = appState.learnedItems.orEmpty(),
            learnStack = appState.learnStack,
            recallAttempts = appState.recallAttempts.orEmpty(),
            localDateStr = today
        )
    }
    val deck = remember(rawDeck, interleaveDeck) {
        if (interleaveDeck) FeynmanEngine.interleaveTopicDeck(rawDeck) else rawDeck
    }
    val activeTopic = remember(deck, selectedTopicId, useCustomTopic, customTopicTitle, customTopicRef) {
        if (useCustomTopic) {
            FeynmanEngine.buildCustomFeynmanTopic(customTopicTitle, customTopicRef, id = "custom_studio")
        } else {
            deck.firstOrNull { it.id == selectedTopicId } ?: deck.firstOrNull()
        }
    }
    val calibration = remember(appState.recallAttempts) {
        FeynmanEngine.computeMetacognitiveCalibration(appState.recallAttempts.orEmpty())
    }
    val currentModeId = FeynmanPromptModeId.fromId(selectedModeId)
    val currentMode = FeynmanEngine.getFeynmanPromptMode(currentModeId)
    val promptText = activeTopic?.let { t ->
        t.customPrompt?.takeIf { currentModeId == FeynmanPromptModeId.DEFINITION }
            ?: FeynmanEngine.buildFeynmanPromptText(currentModeId, t.title)
    } ?: "Choose or add a topic below to begin active retrieval."

    SanctuarySectionCard(
        title = "FEYNMAN RETRIEVAL STUDIO",
        actionLabel = "+ Teach-Back",
        onAction = { showAddDialog = true }
    ) {
        val calColor = when (calibration.status) {
            CalibrationStatus.WATCH_ILLUSION_OF_KNOWING -> CairnStatusWarn
            CalibrationStatus.WELL_CALIBRATED -> CairnStatusPass
            else -> MaterialTheme.colorScheme.primary
        }
        Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("METACOGNITIVE CALIBRATION (DUNLOSKY ET AL.)", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Black, color = calColor)
                Text(calibration.guidance, style = MaterialTheme.typography.bodySmall)
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = interleaveDeck,
                onClick = { interleaveDeck = !interleaveDeck },
                label = { Text(if (interleaveDeck) "🔀 Interleaved Deck" else "📚 Ordered Deck", fontSize = 11.sp) }
            )
            FilterChip(
                selected = useCustomTopic,
                onClick = {
                    useCustomTopic = !useCustomTopic
                    revealed = false
                },
                label = { Text("📝 Quick Custom Topic", fontSize = 11.sp) }
            )
        }

        if (useCustomTopic) {
            OutlinedTextField(
                value = customTopicTitle,
                onValueChange = { customTopicTitle = it; revealed = false },
                label = { Text("Topic / Concept Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = customTopicRef,
                onValueChange = { customTopicRef = it },
                label = { Text("Optional Reference Explanation") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )
        } else if (deck.isNotEmpty()) {
            val dueCount = deck.count { it.isDue }
            Text("Deck (${deck.size} topics • $dueCount due)", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                deck.take(20).forEach { topic ->
                    val isSelected = activeTopic?.id == topic.id
                    val dueTag = if (topic.isDue) " • due" else ""
                    FilterChip(
                        selected = isSelected,
                        onClick = {
                            selectedTopicId = topic.id
                            revealed = false
                            draftAnswer = ""
                            confidence = null
                        },
                        label = {
                            Text(
                                "${topic.emoji} ${topic.title.take(20)}$dueTag",
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    )
                }
            }
        }

        if (activeTopic != null && (!useCustomTopic || customTopicTitle.isNotBlank())) {
            val modesToShow = if (showMoreModes) FeynmanEngine.FEYNMAN_PROMPT_MODES else FeynmanEngine.RECOMMENDED_FEYNMAN_MODES
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                modesToShow.forEach { mode ->
                    FilterChip(
                        selected = currentModeId == mode.id,
                        onClick = { selectedModeId = mode.id.id; revealed = false },
                        label = { Text(mode.shortLabel, fontSize = 11.sp) }
                    )
                }
                FilterChip(
                    selected = showMoreModes,
                    onClick = { showMoreModes = !showMoreModes },
                    label = { Text(if (showMoreModes) "Fewer modes" else "More modes (+${FeynmanEngine.MORE_FEYNMAN_MODES.size})", fontSize = 11.sp) }
                )
            }

            Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("${currentMode.label} • ${activeTopic.category}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    Text(promptText, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                    Text("Hint: ${currentMode.hint}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            Text("1. Confidence BEFORE revealing (1=guessing, 5=certain)", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                (1..5).forEach { lvl ->
                    FilterChip(
                        selected = confidence == lvl,
                        onClick = { confidence = lvl },
                        label = { Text("$lvl/5", fontSize = 11.sp) }
                    )
                }
            }

            OutlinedTextField(
                value = draftAnswer,
                onValueChange = { draftAnswer = it },
                label = { Text("2. Retrieve in your own words before peeking") },
                minLines = 3,
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = { revealed = true },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (revealed) "Refresh Structural Feedback" else "Check & Reveal Reference")
            }

            if (revealed) {
                val feedback = FeynmanEngine.evaluateFeynmanAttempt(
                    modeId = currentModeId,
                    topicTitle = activeTopic.title,
                    answer = draftAnswer,
                    referenceAnswer = activeTopic.referenceAnswer,
                    confidence = confidence
                )
                Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(feedback.referenceBanner, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.primary)
                        feedback.referenceText?.let { ref ->
                            Text(ref, style = MaterialTheme.typography.bodySmall)
                        }
                        Text("Next move: ${feedback.specificMove}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                        feedback.confidenceNotice?.let { notice ->
                            Text(notice, style = MaterialTheme.typography.labelSmall, color = CairnStatusWarn)
                        }
                    }
                }

                Text("3. How did retrieval feel?", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("hard" to "Hard", "ok" to "Solid / OK", "easy" to "Easy").forEach { (id, lbl) ->
                        FilterChip(selected = difficulty == id, onClick = { difficulty = id }, label = { Text(lbl, fontSize = 11.sp) })
                    }
                }

                Text("4. Schedule next review & save (+20 XP)", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FeynmanEngine.SIMPLE_REVIEW_OPTIONS.forEach { opt ->
                        OutlinedButton(
                            onClick = {
                                viewModel.recordFeynmanRecallAttempt(
                                    topic = activeTopic,
                                    modeId = currentModeId,
                                    prompt = promptText,
                                    userAnswer = draftAnswer,
                                    confidence = confidence,
                                    difficulty = difficulty,
                                    reviewChoice = opt
                                )
                                draftAnswer = ""
                                revealed = false
                                confidence = null
                            },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text("${opt.label} (${opt.intervalDays}d)", fontSize = 11.sp)
                        }
                    }
                }
            }
        }
    }

    SanctuarySectionCard(
        title = "TEACH-BACK VAULT (${appState.learnStack.size})",
        actionLabel = "+ Teach-Back",
        onAction = { showAddDialog = true }
    ) {
        if (appState.learnStack.isEmpty()) {
            Text("Explain a concept simply in your own words to lock it in (+20 XP).", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        appState.learnStack.forEach { item ->
            Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("🧠 ${item.title}", fontWeight = FontWeight.Bold)
                        Text(item.nextReviewDue ?: item.learnedDate, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (item.summary.isNotBlank()) Text(item.summary, style = MaterialTheme.typography.bodySmall)
                    val explanation = item.userExplanation ?: item.teachBackNote
                    if (!explanation.isNullOrBlank()) {
                        Text("Teach-Back: $explanation", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var title by remember { mutableStateOf("") }
        var summary by remember { mutableStateOf("") }
        var whyNote by remember { mutableStateOf("") }
        var teachBack by remember { mutableStateOf("") }
        Dialog(onDismissRequest = { showAddDialog = false }) {
            Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface) {
                Column(modifier = Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Feynman Teach-Back Entry", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Concept Learned") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = summary, onValueChange = { summary = it }, label = { Text("Core Summary") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = whyNote, onValueChange = { whyNote = it }, label = { Text("Why It Matters") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = teachBack, onValueChange = { teachBack = it }, label = { Text("Explain Like I'm 12") }, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = { showAddDialog = false }, modifier = Modifier.weight(1f)) { Text("Cancel") }
                        Button(
                            onClick = {
                                if (title.isNotBlank()) {
                                    viewModel.addFeynmanLearnItem(title, "Feynman", summary, whyNote, teachBack)
                                    showAddDialog = false
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("Save (+20 XP)") }
                    }
                }
            }
        }
    }
}

// === HUB 9: LIBRARY (BOOKS & MASTERCLASS VIDEOS) ===
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LibraryBooksAndVideosHubSection(
    appState: AppState,
    viewModel: SanctuaryViewModel
) {
    val context = LocalContext.current
    var filter by rememberSaveable { mutableStateOf("all") } // all | books | videos
    var logReadingBook by remember { mutableStateOf<BookResourceItem?>(null) }
    var showAddBook by remember { mutableStateOf(false) }
    var showAddVideo by remember { mutableStateOf(false) }

    SanctuarySectionCard(
        title = "BOOKS & MASTERCLASS LIBRARY",
        actionLabel = "+ Book",
        onAction = { showAddBook = true }
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(selected = filter == "all", onClick = { filter = "all" }, label = { Text("All", fontSize = 11.sp) })
                FilterChip(selected = filter == "books", onClick = { filter = "books" }, label = { Text("Books (${appState.bookResources.size})", fontSize = 11.sp) })
                FilterChip(selected = filter == "videos", onClick = { filter = "videos" }, label = { Text("Videos (${appState.videoResources.size})", fontSize = 11.sp) })
            }
            OutlinedButton(onClick = { showAddVideo = true }, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)) {
                Text("+ Video", fontSize = 11.sp)
            }
        }

        if (filter == "all" || filter == "books") {
            appState.bookResources.forEach { book ->
                Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                    Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${book.coverEmoji} ${book.title}", fontWeight = FontWeight.Bold)
                                Text("${book.author} • ${book.pagesRead}/${book.totalPages}p (${book.readingProgressPercent}%)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Button(onClick = { logReadingBook = book }, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)) {
                                Text("Log Pages", fontSize = 11.sp)
                            }
                        }
                        LinearProgressIndicator(progress = { (book.readingProgressPercent / 100f).coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth().height(6.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            listOf("want_to_read", "reading", "completed").forEach { st ->
                                FilterChip(
                                    selected = book.status == st,
                                    onClick = { viewModel.updateBookStatusAndRating(book.id, st, null) },
                                    label = { Text(st.replace('_', ' '), fontSize = 10.sp) }
                                )
                            }
                        }
                    }
                }
            }
        }

        if (filter == "all" || filter == "videos") {
            appState.videoResources.forEach { vid ->
                Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                    Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${vid.thumbnailEmoji} ${vid.title}", fontWeight = FontWeight.Bold)
                            Text("${vid.instructor ?: vid.category} ${vid.durationLabel}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { viewModel.toggleVideoFavorite(vid.id) }) {
                            Icon(if (vid.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder, contentDescription = "Favorite")
                        }
                        if (vid.url.isNotBlank()) {
                            IconButton(onClick = {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(vid.url)))
                                }
                            }) {
                                Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = "Open Video")
                            }
                        }
                    }
                }
            }
        }
    }

    if (logReadingBook != null) {
        val bk = logReadingBook!!
        var pagesStr by remember { mutableStateOf("20") }
        var minsStr by remember { mutableStateOf("25") }
        var quote by remember { mutableStateOf("") }
        Dialog(onDismissRequest = { logReadingBook = null }) {
            Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface) {
                Column(modifier = Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Log Reading: ${bk.title}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = pagesStr, onValueChange = { pagesStr = it.filter(Char::isDigit) }, label = { Text("Pages Read") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = minsStr, onValueChange = { minsStr = it.filter(Char::isDigit) }, label = { Text("Minutes") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(value = quote, onValueChange = { quote = it }, label = { Text("Favorite Quote / Insight") }, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = { logReadingBook = null }, modifier = Modifier.weight(1f)) { Text("Cancel") }
                        Button(
                            onClick = {
                                viewModel.logBookReadingSession(
                                    bookId = bk.id,
                                    pagesRead = pagesStr.toIntOrNull() ?: 10,
                                    durationMinutes = minsStr.toIntOrNull() ?: 15,
                                    quote = quote.takeIf { it.isNotBlank() }
                                )
                                logReadingBook = null
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("Save") }
                    }
                }
            }
        }
    }

    if (showAddBook) {
        var title by remember { mutableStateOf("") }
        var author by remember { mutableStateOf("") }
        var pages by remember { mutableStateOf("250") }
        Dialog(onDismissRequest = { showAddBook = false }) {
            Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface) {
                Column(modifier = Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Add Book", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = author, onValueChange = { author = it }, label = { Text("Author") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = pages, onValueChange = { pages = it.filter(Char::isDigit) }, label = { Text("Total Pages") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = { showAddBook = false }, modifier = Modifier.weight(1f)) { Text("Cancel") }
                        Button(onClick = {
                            if (title.isNotBlank()) {
                                viewModel.addCustomBook(title, author, pages.toIntOrNull() ?: 250, "Self-Growth")
                                showAddBook = false
                            }
                        }, modifier = Modifier.weight(1f)) { Text("Add") }
                    }
                }
            }
        }
    }

    if (showAddVideo) {
        var title by remember { mutableStateOf("") }
        var instructor by remember { mutableStateOf("") }
        var url by remember { mutableStateOf("") }
        Dialog(onDismissRequest = { showAddVideo = false }) {
            Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface) {
                Column(modifier = Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Add Masterclass Video", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = instructor, onValueChange = { instructor = it }, label = { Text("Instructor") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = url, onValueChange = { url = it }, label = { Text("Video URL") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = { showAddVideo = false }, modifier = Modifier.weight(1f)) { Text("Cancel") }
                        Button(onClick = {
                            if (title.isNotBlank()) {
                                viewModel.addMasterclassVideo(title, instructor, url, "Masterclass")
                                showAddVideo = false
                            }
                        }, modifier = Modifier.weight(1f)) { Text("Add") }
                    }
                }
            }
        }
    }
}

// === HUB 10: EXPLORATIONS BUCKET LIST ===
@Composable
private fun ExplorationsHubSection(
    appState: AppState,
    viewModel: SanctuaryViewModel
) {
    var showAdd by remember { mutableStateOf(false) }

    SanctuarySectionCard(
        title = "EXPLORATIONS & THINGS TO DO",
        actionLabel = "+ Idea",
        onAction = { showAdd = true }
    ) {
        val list = appState.explorationItems.orEmpty()
        if (list.isEmpty()) {
            Text("Capture dream projects, skills, or trips — convert any idea into a goal in 1 tap.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        list.forEach { item ->
            val converted = item.status == "converted_to_goal"
            Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("💡 ${item.title}", fontWeight = FontWeight.Bold)
                        if (item.motivation.isNotBlank()) {
                            Text(item.motivation, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    if (converted) {
                        Text("✓ Goal", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelSmall)
                    } else {
                        Button(onClick = { viewModel.convertExplorationToGoal(item.id) }, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)) {
                            Icon(Icons.Default.RocketLaunch, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Make Goal", fontSize = 11.sp)
                        }
                    }
                }
            }
        }
    }

    if (showAdd) {
        var title by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        var why by remember { mutableStateOf("") }
        Dialog(onDismissRequest = { showAdd = false }) {
            Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface) {
                Column(modifier = Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("New Exploration Idea", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Idea / Thing To Do") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = why, onValueChange = { why = it }, label = { Text("Why It Excites You") }, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = { showAdd = false }, modifier = Modifier.weight(1f)) { Text("Cancel") }
                        Button(onClick = {
                            if (title.isNotBlank()) {
                                viewModel.addExploration(title, desc, why)
                                showAdd = false
                            }
                        }, modifier = Modifier.weight(1f)) { Text("Save") }
                    }
                }
            }
        }
    }
}

// === HUB 11: COMPOUNDING METRICS ===
@Composable
private fun CompoundingHubSection(
    appState: AppState,
    viewModel: SanctuaryViewModel
) {
    var showAdd by remember { mutableStateOf(false) }

    SanctuarySectionCard(
        title = "COMPOUNDING LONG-TERM TRAJECTORIES",
        actionLabel = "+ Metric",
        onAction = { showAdd = true }
    ) {
        val metrics = appState.compoundingMetrics.orEmpty()
        if (metrics.isEmpty()) {
            Text("Track cumulative compounding curves (essays written, savings, pull-ups, hours).", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        metrics.forEach { m ->
            val pct = (m.currentValue / max(1.0, m.targetValue)).toFloat().coerceIn(0f, 1f)
            val lineColor = MaterialTheme.colorScheme.primary
            Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("📈 ${m.goalId}", fontWeight = FontWeight.Bold)
                            Text("${m.currentValue.roundToInt()} / ${m.targetValue.roundToInt()} ${m.unit}", style = MaterialTheme.typography.labelSmall)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            OutlinedButton(onClick = { viewModel.logCompoundingDelta(m.id, 1.0) }, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)) { Text("+1") }
                            Button(onClick = { viewModel.logCompoundingDelta(m.id, 5.0) }, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)) { Text("+5") }
                        }
                    }
                    LinearProgressIndicator(progress = { pct }, modifier = Modifier.fillMaxWidth().height(6.dp))
                    if (m.cumulativeHistory.size >= 2) {
                        val pts = m.cumulativeHistory.takeLast(12)
                        val maxY = max(1.0, pts.maxOf { it.value })
                        Canvas(modifier = Modifier.fillMaxWidth().height(46.dp)) {
                            val path = Path()
                            pts.forEachIndexed { idx, p ->
                                val x = if (pts.size == 1) 0f else (idx.toFloat() / (pts.size - 1)) * size.width
                                val y = size.height - ((p.value / maxY).toFloat() * size.height * 0.85f)
                                if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                                drawCircle(color = lineColor, radius = 4f, center = Offset(x, y))
                            }
                            drawPath(path = path, color = lineColor, style = Stroke(width = 3f, cap = StrokeCap.Round))
                        }
                    }
                }
            }
        }
    }

    if (showAdd) {
        var title by remember { mutableStateOf("") }
        var unit by remember { mutableStateOf("reps") }
        var target by remember { mutableStateOf("1000") }
        Dialog(onDismissRequest = { showAdd = false }) {
            Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface) {
                Column(modifier = Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("New Compounding Metric", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Goal Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = unit, onValueChange = { unit = it }, label = { Text("Unit") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = target, onValueChange = { target = it }, label = { Text("Cumulative Target") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = { showAdd = false }, modifier = Modifier.weight(1f)) { Text("Cancel") }
                        Button(onClick = {
                            if (title.isNotBlank()) {
                                viewModel.addCompoundingMetric(title, unit, target.toDoubleOrNull() ?: 100.0)
                                showAdd = false
                            }
                        }, modifier = Modifier.weight(1f)) { Text("Create") }
                    }
                }
            }
        }
    }
}

// === COMPANION MODALS: DIGITAL WELLBEING & IMPACT/RELATIONSHIPS ===
@Composable
private fun DigitalWellbeingModal(
    appState: AppState,
    onDismiss: () -> Unit,
    onAddApp: (name: String, ceilingMinutes: Int, isRisk: Boolean) -> Unit,
    onLogSession: (appName: String, durationMinutes: Int, isIntentional: Boolean) -> Unit
) {
    var appName by remember { mutableStateOf("") }
    var ceilingStr by remember { mutableStateOf("30") }
    var isRisk by remember { mutableStateOf(true) }
    var minsStr by remember { mutableStateOf("15") }
    var intentional by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface) {
            Column(modifier = Modifier.fillMaxWidth().padding(18.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("📱 Digital Wellbeing Guardrails", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black)
                OutlinedTextField(value = appName, onValueChange = { appName = it }, label = { Text("App Name (e.g. YouTube, Social)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(value = ceilingStr, onValueChange = { ceilingStr = it.filter(Char::isDigit) }, label = { Text("Ceiling (m)") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = minsStr, onValueChange = { minsStr = it.filter(Char::isDigit) }, label = { Text("Session (m)") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Checkbox(checked = isRisk, onCheckedChange = { isRisk = it })
                    Text("Doomscroll Risk", style = MaterialTheme.typography.labelSmall)
                    Checkbox(checked = intentional, onCheckedChange = { intentional = it })
                    Text("Intentional Use", style = MaterialTheme.typography.labelSmall)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = {
                        if (appName.isNotBlank()) onAddApp(appName, ceilingStr.toIntOrNull() ?: 30, isRisk)
                    }, modifier = Modifier.weight(1f)) { Text("Track App") }
                    Button(onClick = {
                        if (appName.isNotBlank()) onLogSession(appName, minsStr.toIntOrNull() ?: 15, intentional)
                    }, modifier = Modifier.weight(1f)) { Text("Log Session") }
                }
                HorizontalDivider()
                appState.screenTimeApps.forEach { app ->
                    val todayMins = appState.screenTimeSessions.filter { it.appName.equals(app.name, true) && it.date == DateTimeUtils.todayStr() }.sumOf { it.durationMinutes }
                    Text("• ${app.name}: ${todayMins}/${app.dailyCeilingMinutes}m today", style = MaterialTheme.typography.bodySmall)
                }
                OutlinedButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) { Text("Close") }
            }
        }
    }
}

@Composable
private fun ImpactAndRelationshipsModal(
    appState: AppState,
    onDismiss: () -> Unit,
    onAddContact: (name: String, relType: String, cadenceDays: Int, channel: String) -> Unit,
    onCheckIn: (contactId: String) -> Unit,
    onLogDeed: (title: String, target: String) -> Unit
) {
    var contactName by remember { mutableStateOf("") }
    var cadenceStr by remember { mutableStateOf("7") }
    var deedTitle by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface) {
            Column(modifier = Modifier.fillMaxWidth().padding(18.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("🤝 Relationships & Daily Impact", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(value = deedTitle, onValueChange = { deedTitle = it }, label = { Text("Log Kindness / Good Deed") }, singleLine = true, modifier = Modifier.weight(1f))
                    Button(onClick = {
                        if (deedTitle.isNotBlank()) {
                            onLogDeed(deedTitle, "community")
                            deedTitle = ""
                        }
                    }) { Text("Log") }
                }
                HorizontalDivider()
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(value = contactName, onValueChange = { contactName = it }, label = { Text("Add Contact") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = cadenceStr, onValueChange = { cadenceStr = it.filter(Char::isDigit) }, label = { Text("Days") }, singleLine = true, modifier = Modifier.width(68.dp))
                    Button(onClick = {
                        if (contactName.isNotBlank()) {
                            onAddContact(contactName, "friend", cadenceStr.toIntOrNull() ?: 7, "call")
                            contactName = ""
                        }
                    }) { Text("+") }
                }
                appState.relationshipContacts.forEach { c ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${c.avatarEmoji} ${c.name}", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
                            Text("Every ${c.targetCadenceDays}d • Last: ${c.lastCheckInDate.ifBlank { "Never" }}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        OutlinedButton(onClick = { onCheckIn(c.id) }, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)) {
                            Text("Check In", fontSize = 11.sp)
                        }
                    }
                }
                OutlinedButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) { Text("Close") }
            }
        }
    }
}
