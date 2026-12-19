package com.selfcarehero.nativeapp.ui.components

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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.selfcarehero.nativeapp.domain.DecisionResult
import com.selfcarehero.nativeapp.domain.LifeToolkitEngine
import com.selfcarehero.nativeapp.domain.MatrixItem
import com.selfcarehero.nativeapp.domain.MatrixQuadrant
import com.selfcarehero.nativeapp.domain.SelfCarePsychologyEngine
import com.selfcarehero.nativeapp.domain.SelfCompassionDraft
import com.selfcarehero.nativeapp.domain.ToolkitTab
import com.selfcarehero.nativeapp.ui.theme.CairnMonoFamily
import com.selfcarehero.nativeapp.ui.theme.LocalSanctuaryStyle
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LifeToolkitModal(
    initialTabId: String = ToolkitTab.DUMP.id,
    onDismiss: () -> Unit,
    onCaptureBrainDump: (rawText: String, autoSlot: Boolean, onComplete: () -> Unit) -> Unit,
    onPromoteMatrixItem: (MatrixItem) -> Unit,
    onSaveDecisionToReflect: (question: String, optA: String, optB: String, result: DecisionResult) -> Unit,
    onResetCompleteToast: () -> Unit,
    onSaveCompassionToReflect: (SelfCompassionDraft) -> Unit = {},
    onCopyBoundaryToast: (String) -> Unit = {}
) {
    val style = LocalSanctuaryStyle.current
    var activeTabId by rememberSaveable(initialTabId) {
        mutableStateOf(
            ToolkitTab.entries.firstOrNull { it.id == initialTabId }?.id ?: ToolkitTab.DUMP.id
        )
    }
    val activeTab = remember(activeTabId) {
        ToolkitTab.entries.firstOrNull { it.id == activeTabId } ?: ToolkitTab.DUMP
    }

    // 1. Brain Dump state
    var dumpText by rememberSaveable { mutableStateOf("") }
    var dumpAutoSlot by rememberSaveable { mutableStateOf(false) }
    val dumpLines = remember(dumpText) { LifeToolkitEngine.parseBrainDumpLines(dumpText) }

    // 2. 2x2 Matrix state (local interactive session, matching web RealLifeToolkit)
    var matrixInput by rememberSaveable { mutableStateOf("") }
    var matrixQuadId by rememberSaveable { mutableStateOf(MatrixQuadrant.DO.id) }
    var matrixItems by remember { mutableStateOf(LifeToolkitEngine.defaultMatrixItems()) }
    val selectedQuad = remember(matrixQuadId) {
        MatrixQuadrant.entries.firstOrNull { it.id == matrixQuadId } ?: MatrixQuadrant.DO
    }

    // 3. State Reset timer
    var selectedResetId by rememberSaveable { mutableStateOf(LifeToolkitEngine.RESET_PRESETS.first().id) }
    val selectedReset = remember(selectedResetId) {
        LifeToolkitEngine.RESET_PRESETS.firstOrNull { it.id == selectedResetId }
            ?: LifeToolkitEngine.RESET_PRESETS.first()
    }
    var resetSeconds by remember(selectedReset.id) { mutableIntStateOf(selectedReset.minutes * 60) }
    var resetRunning by remember(selectedReset.id) { mutableStateOf(false) }

    LaunchedEffect(resetRunning, selectedReset.id) {
        while (resetRunning && resetSeconds > 0) {
            delay(1000L)
            resetSeconds = (resetSeconds - 1).coerceAtLeast(0)
            if (resetSeconds == 0) {
                resetRunning = false
                onResetCompleteToast()
            }
        }
    }

    // 4. Weighted Decision Helper state
    var decTitle by rememberSaveable { mutableStateOf("") }
    var optA by rememberSaveable { mutableStateOf("Option A") }
    var optB by rememberSaveable { mutableStateOf("Option B") }
    var scoresA by remember { mutableStateOf(LifeToolkitEngine.defaultScoresA()) }
    var scoresB by remember { mutableStateOf(LifeToolkitEngine.defaultScoresB()) }
    val decisionResult = remember(optA, optB, scoresA, scoresB) {
        LifeToolkitEngine.computeDecisionResult(optA, optB, scoresA, scoresB)
    }

    // 5. Self-Compassion Pause state
    var cpMoment by rememberSaveable { mutableStateOf("") }
    var cpHuman by rememberSaveable { mutableStateOf(SelfCarePsychologyEngine.COMMON_HUMANITY_REMINDERS.first()) }
    var cpKind by rememberSaveable { mutableStateOf("") }
    val compassionDraft = remember(cpMoment, cpHuman, cpKind) {
        SelfCompassionDraft(moment = cpMoment, humanTruth = cpHuman, kindWords = cpKind)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 640.dp)
                .padding(horizontal = 12.dp, vertical = 20.dp)
                .imePadding(),
            shape = RoundedCornerShape(20.dp),
            color = style.surface,
            border = BorderStroke(1.dp, style.lineStrong),
            tonalElevation = 0.dp,
            shadowElevation = 0.dp
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CategoryIconTile(category = "systems", size = CategoryTileSize.MD)
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Life Toolkit",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontFamily = style.displayFontFamily
                                ),
                                fontWeight = FontWeight.SemiBold,
                                color = style.text,
                                modifier = Modifier.semantics { heading() }
                            )
                            Text(
                                text = "Quiet offline tools to clear your head, sort priorities, reset energy, and care for yourself.",
                                style = MaterialTheme.typography.bodySmall,
                                color = style.text2,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(style.controlCorner))
                            .clickable(role = Role.Button, onClick = onDismiss)
                            .semantics {
                                role = Role.Button
                                contentDescription = "Close Life Toolkit"
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(style.controlCorner))
                                .background(style.surfaceSunken)
                                .border(1.dp, style.line, RoundedCornerShape(style.controlCorner)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = CairnIcons.X,
                                contentDescription = null,
                                tint = style.text2,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                HorizontalDivider(color = style.line, thickness = 1.dp)

                // Scrollable single-row tab strip (untruncated labels, 48dp touch height, Role.Tab)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(style.surfaceSunken.copy(alpha = 0.65f))
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ToolkitTab.entries.forEach { tab ->
                        val active = activeTab == tab
                        val tabCategory = when (tab) {
                            ToolkitTab.DUMP -> "learning"
                            ToolkitTab.MATRIX -> "deep-work"
                            ToolkitTab.RESET -> "rest"
                            ToolkitTab.DECIDE -> "systems"
                            ToolkitTab.COMPASSION -> "relationships"
                            ToolkitTab.BOUNDARIES -> "health"
                        }
                        val tabPal = style.categoryPalette(tabCategory)
                        val icon = when (tab) {
                            ToolkitTab.DUMP -> CairnIcons.Brain
                            ToolkitTab.MATRIX -> CairnIcons.Grid2x2
                            ToolkitTab.RESET -> CairnIcons.Wind
                            ToolkitTab.DECIDE -> CairnIcons.Scale
                            ToolkitTab.COMPASSION -> CairnIcons.Heart
                            ToolkitTab.BOUNDARIES -> CairnIcons.HeartHandshake
                        }
                        Surface(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(style.controlCorner))
                                .clickable(role = Role.Tab) { activeTabId = tab.id }
                                .semantics {
                                    role = Role.Tab
                                    selected = active
                                    contentDescription = tab.label
                                },
                            shape = RoundedCornerShape(style.controlCorner),
                            color = if (active) tabPal.soft else Color.Transparent,
                            border = if (active) BorderStroke(1.5.dp, tabPal.main) else null,
                            tonalElevation = 0.dp
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = if (active) tabPal.main else style.text2,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                    color = if (active) tabPal.ink else style.text2,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = style.line, thickness = 1.dp)

                // Body
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    when (activeTab) {
                        ToolkitTab.DUMP -> {
                            BrainDumpTabContent(
                                dumpText = dumpText,
                                onDumpTextChange = { dumpText = it },
                                dumpLines = dumpLines,
                                autoSlot = dumpAutoSlot,
                                onAutoSlotChange = { dumpAutoSlot = it },
                                onSubmit = {
                                    onCaptureBrainDump(dumpText, dumpAutoSlot) {
                                        dumpText = ""
                                        onDismiss()
                                    }
                                }
                            )
                        }

                        ToolkitTab.MATRIX -> {
                            PriorityMatrixTabContent(
                                input = matrixInput,
                                onInputChange = { matrixInput = it },
                                selectedQuad = selectedQuad,
                                onSelectQuad = { matrixQuadId = it.id },
                                items = matrixItems,
                                onAddItem = {
                                    val trimmed = matrixInput.trim()
                                    if (trimmed.isNotEmpty()) {
                                        val nextId = "mx-${System.currentTimeMillis()}"
                                        matrixItems = listOf(MatrixItem(nextId, trimmed, selectedQuad)) + matrixItems
                                        matrixInput = ""
                                    }
                                },
                                onClearDropItem = { id ->
                                    matrixItems = matrixItems.filterNot { it.id == id }
                                },
                                onPromoteItem = { item ->
                                    onPromoteMatrixItem(item)
                                    matrixItems = matrixItems.filterNot { it.id == item.id }
                                }
                            )
                        }

                        ToolkitTab.RESET -> {
                            StateResetTabContent(
                                selectedResetId = selectedReset.id,
                                onSelectReset = { selectedResetId = it },
                                resetSeconds = resetSeconds,
                                resetRunning = resetRunning,
                                onToggleRunning = {
                                    if (resetSeconds == 0) {
                                        resetSeconds = selectedReset.minutes * 60
                                        resetRunning = true
                                    } else {
                                        resetRunning = !resetRunning
                                    }
                                },
                                onRestart = {
                                    resetRunning = false
                                    resetSeconds = selectedReset.minutes * 60
                                }
                            )
                        }

                        ToolkitTab.DECIDE -> {
                            DecisionHelperTabContent(
                                decTitle = decTitle,
                                onDecTitleChange = { decTitle = it },
                                optA = optA,
                                onOptAChange = { optA = it },
                                optB = optB,
                                onOptBChange = { optB = it },
                                scoresA = scoresA,
                                scoresB = scoresB,
                                onScoreAChange = { id, value -> scoresA = scoresA + (id to value) },
                                onScoreBChange = { id, value -> scoresB = scoresB + (id to value) },
                                result = decisionResult,
                                onSaveToReflect = {
                                    onSaveDecisionToReflect(decTitle, optA, optB, decisionResult)
                                    decTitle = ""
                                }
                            )
                        }

                        ToolkitTab.COMPASSION -> {
                            SelfCompassionTabContent(
                                draft = compassionDraft,
                                onMomentChange = { cpMoment = it },
                                onHumanChange = { cpHuman = it },
                                onKindWordsChange = { cpKind = it },
                                onSaveToReflect = {
                                    onSaveCompassionToReflect(compassionDraft)
                                    cpMoment = ""
                                    cpKind = ""
                                }
                            )
                        }

                        ToolkitTab.BOUNDARIES -> {
                            BoundariesTabContent(onCopied = onCopyBoundaryToast)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BrainDumpTabContent(
    dumpText: String,
    onDumpTextChange: (String) -> Unit,
    dumpLines: List<String>,
    autoSlot: Boolean,
    onAutoSlotChange: (Boolean) -> Unit,
    onSubmit: () -> Unit
) {
    val style = LocalSanctuaryStyle.current
    Text(
        text = "Put every stray task or worry on its own line. Cairn gently guesses the category and duration so you can place them cleanly onto your day canvas.",
        style = MaterialTheme.typography.bodySmall,
        color = style.text2
    )
    OutlinedTextField(
        value = dumpText,
        onValueChange = onDumpTextChange,
        minLines = 4,
        maxLines = 8,
        label = { Text("One thought per line") },
        placeholder = {
            Text("Walk outside for 20 minutes\nDraft project outline\nCall mom to check in\nOrganize weekly budget")
        },
        modifier = Modifier.fillMaxWidth()
    )

    if (dumpLines.isNotEmpty()) {
        CairnSunkenBox(contentPadding = PaddingValues(12.dp)) {
            Text(
                text = "Ready to capture (${dumpLines.size})",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = style.text
            )
            dumpLines.forEach { line ->
                val meta = LifeToolkitEngine.inferQuickBlockMeta(line)
                val pal = style.categoryPalette(meta.category)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f).padding(end = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CategoryGlyph(category = meta.category, size = 14.dp, tint = pal.main)
                        Text(
                            text = line,
                            style = MaterialTheme.typography.bodySmall,
                            color = style.text,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = "${meta.durationMinutes}m · ${pal.shortLabel}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                        color = pal.ink
                    )
                }
            }
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        CairnSelectChip(
            label = "Inbox tray",
            icon = CairnIcons.Inbox,
            selected = !autoSlot,
            isEmberHighlight = false,
            onClick = { onAutoSlotChange(false) },
            modifier = Modifier.weight(1f)
        )
        CairnSelectChip(
            label = "Auto-fit today",
            icon = CairnIcons.Clock,
            selected = autoSlot,
            isEmberHighlight = true,
            onClick = { onAutoSlotChange(true) },
            modifier = Modifier.weight(1f)
        )
    }

    CairnPrimaryButton(
        onClick = onSubmit,
        enabled = dumpLines.isNotEmpty(),
        containerColor = style.ember,
        contentColor = style.onEmber,
        modifier = Modifier.fillMaxWidth()
    ) {
        val countPrefix = if (dumpLines.isNotEmpty()) "${dumpLines.size} " else ""
        Text("Capture ${countPrefix}to Time Blocking", style = MaterialTheme.typography.labelLarge)
        Spacer(Modifier.width(6.dp))
        Icon(CairnIcons.ArrowRight, contentDescription = null, modifier = Modifier.size(16.dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PriorityMatrixTabContent(
    input: String,
    onInputChange: (String) -> Unit,
    selectedQuad: MatrixQuadrant,
    onSelectQuad: (MatrixQuadrant) -> Unit,
    items: List<MatrixItem>,
    onAddItem: () -> Unit,
    onClearDropItem: (String) -> Unit,
    onPromoteItem: (MatrixItem) -> Unit
) {
    val style = LocalSanctuaryStyle.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        OutlinedTextField(
            value = input,
            onValueChange = onInputChange,
            singleLine = true,
            label = { Text("Competing item") },
            placeholder = { Text("Add something pulling attention...") },
            modifier = Modifier.weight(1f)
        )
        CairnPrimaryButton(
            onClick = onAddItem,
            enabled = input.isNotBlank()
        ) {
            Text("Sort", style = MaterialTheme.typography.labelLarge)
        }
    }

    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        MatrixQuadrant.entries.forEach { q ->
            CairnSelectChip(
                label = q.title,
                selected = selectedQuad == q,
                isEmberHighlight = q == MatrixQuadrant.DO,
                onClick = { onSelectQuad(q) }
            )
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        MatrixQuadrant.entries.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                pair.forEach { quad ->
                    val palette = style.categoryPalette(quad.categoryKey)
                    val quadItems = items.filter { it.quadrant == quad }
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(style.cardCorner),
                        color = palette.soft,
                        border = BorderStroke(1.dp, palette.border),
                        tonalElevation = 0.dp
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = quad.title,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.ink
                            )
                            Text(
                                text = quad.hint,
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.ink.copy(alpha = 0.78f)
                            )
                            if (quadItems.isEmpty()) {
                                Text(
                                    text = "Empty — calm space.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.ink.copy(alpha = 0.65f),
                                    modifier = Modifier.padding(vertical = 4.dp)
                                )
                            } else {
                                quadItems.forEach { item ->
                                    Surface(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(style.smallCorner),
                                        color = style.surface.copy(alpha = 0.92f),
                                        border = BorderStroke(1.dp, palette.border),
                                        tonalElevation = 0.dp
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = item.text,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = style.text,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Surface(
                                                modifier = Modifier
                                                    .heightIn(min = 48.dp)
                                                    .clip(RoundedCornerShape(style.smallCorner))
                                                    .clickable(role = Role.Button) {
                                                        if (quad == MatrixQuadrant.DROP) {
                                                            onClearDropItem(item.id)
                                                        } else {
                                                            onPromoteItem(item)
                                                        }
                                                    },
                                                shape = RoundedCornerShape(style.smallCorner),
                                                color = style.surfaceSunken,
                                                border = BorderStroke(1.dp, style.line),
                                                tonalElevation = 0.dp
                                            ) {
                                                Box(
                                                    contentAlignment = Alignment.Center,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                                ) {
                                                    Text(
                                                        text = quad.actionLabel,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = if (quad == MatrixQuadrant.DROP) style.text2 else palette.ink
                                                    )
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
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StateResetTabContent(
    selectedResetId: String,
    onSelectReset: (String) -> Unit,
    resetSeconds: Int,
    resetRunning: Boolean,
    onToggleRunning: () -> Unit,
    onRestart: () -> Unit
) {
    val style = LocalSanctuaryStyle.current
    val preset = LifeToolkitEngine.RESET_PRESETS.firstOrNull { it.id == selectedResetId }
        ?: LifeToolkitEngine.RESET_PRESETS.first()
    val palette = style.categoryPalette(preset.category)
    val totalSec = (preset.minutes * 60).coerceAtLeast(1)
    val progress = ((totalSec - resetSeconds).toFloat() / totalSec.toFloat()).coerceIn(0f, 1f)
    val minsPart = resetSeconds / 60
    val secsPart = (resetSeconds % 60).toString().padStart(2, '0')

    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        LifeToolkitEngine.RESET_PRESETS.forEach { item ->
            CairnSelectChip(
                label = item.mood,
                selected = item.id == preset.id,
                isEmberHighlight = false,
                onClick = { onSelectReset(item.id) }
            )
        }
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(style.cardCorner),
        color = style.surfaceSunken,
        border = BorderStroke(1.dp, palette.border),
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CategoryIconTile(category = preset.category, size = CategoryTileSize.MD)
                    Column {
                        Text(
                            text = "${preset.mood} reset",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = style.displayFontFamily
                            ),
                            fontWeight = FontWeight.SemiBold,
                            color = style.text
                        )
                        Text(
                            text = "${preset.subtitle} · ${preset.minutes} min gentle check-in",
                            style = MaterialTheme.typography.bodySmall,
                            color = style.text2
                        )
                    }
                }
                Text(
                    text = "$minsPart:$secsPart",
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontFamily = CairnMonoFamily,
                        fontSize = 24.sp
                    ),
                    fontWeight = FontWeight.SemiBold,
                    color = style.emberText,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                )
            }

            BreathingRiverStone(
                elapsedSeconds = (totalSec - resetSeconds).coerceAtLeast(0),
                isRunning = resetRunning,
                categoryKey = preset.category
            )

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
            ) {
                drawRoundRect(
                    color = style.line,
                    topLeft = Offset.Zero,
                    size = Size(size.width, size.height),
                    cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
                )
                if (progress > 0f) {
                    drawRoundRect(
                        color = style.ember,
                        topLeft = Offset.Zero,
                        size = Size(size.width * progress, size.height),
                        cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                preset.steps.forEachIndexed { idx, step ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Surface(
                            modifier = Modifier.size(22.dp),
                            shape = RoundedCornerShape(6.dp),
                            color = style.surface,
                            border = BorderStroke(1.dp, style.line),
                            tonalElevation = 0.dp
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "${idx + 1}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                                    color = style.text2
                                )
                            }
                        }
                        Text(
                            text = step,
                            style = MaterialTheme.typography.bodySmall,
                            color = style.text,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CairnPrimaryButton(
                    onClick = onToggleRunning,
                    containerColor = style.ember,
                    contentColor = style.onEmber,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = if (resetRunning) CairnIcons.Pause else CairnIcons.Play,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = when {
                            resetRunning -> "Pause"
                            resetSeconds == 0 -> "Restart reset"
                            else -> "Begin reset"
                        },
                        style = MaterialTheme.typography.labelLarge
                    )
                }
                CairnSecondaryButton(
                    onClick = onRestart,
                    modifier = Modifier.semantics { contentDescription = "Restart reset timer" }
                ) {
                    Icon(CairnIcons.RotateCcw, contentDescription = null, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

@Composable
private fun DecisionHelperTabContent(
    decTitle: String,
    onDecTitleChange: (String) -> Unit,
    optA: String,
    onOptAChange: (String) -> Unit,
    optB: String,
    onOptBChange: (String) -> Unit,
    scoresA: Map<String, Int>,
    scoresB: Map<String, Int>,
    onScoreAChange: (String, Int) -> Unit,
    onScoreBChange: (String, Int) -> Unit,
    result: DecisionResult,
    onSaveToReflect: () -> Unit
) {
    val style = LocalSanctuaryStyle.current
    val palA = style.categoryPalette("deep-work")
    val palB = style.categoryPalette("systems")

    OutlinedTextField(
        value = decTitle,
        onValueChange = onDecTitleChange,
        singleLine = true,
        label = { Text("Decision question") },
        placeholder = { Text("e.g., Ship v1 tonight vs polish tomorrow") },
        modifier = Modifier.fillMaxWidth()
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OutlinedTextField(
            value = optA,
            onValueChange = onOptAChange,
            singleLine = true,
            label = { Text("Path A", color = palA.ink) },
            modifier = Modifier.weight(1f)
        )
        OutlinedTextField(
            value = optB,
            onValueChange = onOptBChange,
            singleLine = true,
            label = { Text("Path B", color = palB.ink) },
            modifier = Modifier.weight(1f)
        )
    }

    CairnSunkenBox(contentPadding = PaddingValues(12.dp)) {
        LifeToolkitEngine.DECISION_CRITERIA.forEach { criterion ->
            val valA = scoresA[criterion.id] ?: 3
            val valB = scoresB[criterion.id] ?: 3
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = criterion.label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Medium,
                        color = style.text
                    )
                    Text(
                        text = "$valA vs $valB",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                        color = style.text2
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = optA.ifBlank { "Option A" },
                            style = MaterialTheme.typography.labelSmall,
                            color = palA.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        CairnSlider(
                            value = valA.toFloat(),
                            onValueChange = { onScoreAChange(criterion.id, it.roundToInt().coerceIn(1, 5)) },
                            valueRange = 1f..5f,
                            steps = 3
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = optB.ifBlank { "Option B" },
                            style = MaterialTheme.typography.labelSmall,
                            color = palB.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        CairnSlider(
                            value = valB.toFloat(),
                            onValueChange = { onScoreBChange(criterion.id, it.roundToInt().coerceIn(1, 5)) },
                            valueRange = 1f..5f,
                            steps = 3
                        )
                    }
                }
            }
        }
    }

    CairnCard {
        val fracA = (result.pctA / 100f).coerceIn(0f, 1f)
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(6.dp))
        ) {
            drawRect(color = palB.main, topLeft = Offset.Zero, size = size)
            drawRect(color = palA.main, topLeft = Offset.Zero, size = Size(size.width * fracA, size.height))
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f).padding(end = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(CairnIcons.Sparkles, contentDescription = null, tint = style.ember, modifier = Modifier.size(16.dp))
                Text(
                    text = "Leaning: ${result.winnerLabel}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text
                )
            }
            CairnSecondaryButton(onClick = onSaveToReflect) {
                Icon(CairnIcons.Check, contentDescription = null, tint = style.ok, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(5.dp))
                Text("Save to Reflect", style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SelfCompassionTabContent(
    draft: SelfCompassionDraft,
    onMomentChange: (String) -> Unit,
    onHumanChange: (String) -> Unit,
    onKindWordsChange: (String) -> Unit,
    onSaveToReflect: () -> Unit
) {
    val style = LocalSanctuaryStyle.current
    val rosePal = style.categoryPalette("relationships")
    val joyPal = style.categoryPalette("joy")
    val previewLetter = remember(draft) { SelfCarePsychologyEngine.buildSelfCompassionLetter(draft) }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(style.cardCorner),
        color = rosePal.soft,
        border = BorderStroke(1.dp, rosePal.border),
        tonalElevation = 0.dp
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CategoryIconTile(category = "relationships", size = CategoryTileSize.MD) { tint ->
                Icon(CairnIcons.Heart, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Three gentle steps (Kristin Neff)",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = rosePal.ink
                )
                Text(
                    text = "Notice what hurts, remember you are not alone, and speak to yourself like someone you love.",
                    style = MaterialTheme.typography.bodySmall,
                    color = rosePal.ink.copy(alpha = 0.85f)
                )
            }
        }
    }

    OutlinedTextField(
        value = draft.moment,
        onValueChange = onMomentChange,
        minLines = 2,
        maxLines = 4,
        label = { Text("1. What feels hard right now?") },
        placeholder = { Text("e.g., I felt behind and started being harsh with myself...") },
        modifier = Modifier.fillMaxWidth()
    )

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = "2. Shared humanity reminder",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = style.text
        )
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            SelfCarePsychologyEngine.COMMON_HUMANITY_REMINDERS.forEach { reminder ->
                val shortChip = reminder.split(",").first().take(34)
                CairnSelectChip(
                    label = shortChip,
                    selected = draft.humanTruth == reminder,
                    isEmberHighlight = false,
                    onClick = { onHumanChange(reminder) },
                    modifier = Modifier.heightIn(min = 48.dp)
                )
            }
        }
        Text(
            text = draft.humanTruth,
            style = MaterialTheme.typography.bodySmall,
            color = style.text2
        )
    }

    OutlinedTextField(
        value = draft.kindWords,
        onValueChange = onKindWordsChange,
        minLines = 2,
        maxLines = 4,
        label = { Text("3. What would you tell a dear friend?") },
        placeholder = { Text("e.g., You are trying with real care. One small breath is enough right now.") },
        modifier = Modifier.fillMaxWidth()
    )

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(style.cardCorner),
        color = joyPal.soft,
        border = BorderStroke(1.dp, joyPal.border),
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(CairnIcons.Sparkles, contentDescription = null, tint = joyPal.main, modifier = Modifier.size(14.dp))
                Text(
                    text = "Your compassion note",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = joyPal.ink
                )
            }
            Text(
                text = previewLetter,
                style = MaterialTheme.typography.bodySmall,
                color = joyPal.ink
            )
        }
    }

    CairnPrimaryButton(
        onClick = onSaveToReflect,
        containerColor = style.ember,
        contentColor = style.onEmber,
        modifier = Modifier.fillMaxWidth()
    ) {
        Icon(CairnIcons.Heart, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text("Save to Reflect", style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
private fun BoundariesTabContent(
    onCopied: (String) -> Unit
) {
    val style = LocalSanctuaryStyle.current
    val clipboard = LocalClipboardManager.current
    var copiedId by remember { mutableStateOf<String?>(null) }

    Text(
        text = "Kind, honest words protect both your peace and your relationships. Tap any script to copy it verbatim and tweak it to sound like you.",
        style = MaterialTheme.typography.bodySmall,
        color = style.text2
    )

    SelfCarePsychologyEngine.BOUNDARY_SCRIPTS.forEach { item ->
        val pal = style.categoryPalette(item.categoryKey)
        val isCopied = copiedId == item.id
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(style.cardCorner),
            color = pal.soft,
            border = BorderStroke(1.dp, pal.border),
            tonalElevation = 0.dp
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CategoryIconTile(category = item.categoryKey, size = CategoryTileSize.SM) { tint ->
                            Icon(
                                CairnIcons.HeartHandshake,
                                contentDescription = null,
                                tint = tint,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                        Column {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = style.displayFontFamily
                                ),
                                fontWeight = FontWeight.SemiBold,
                                color = pal.ink
                            )
                            Text(
                                text = item.situation,
                                style = MaterialTheme.typography.labelSmall,
                                color = pal.ink.copy(alpha = 0.78f)
                            )
                        }
                    }
                }
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(style.smallCorner),
                    color = style.surface.copy(alpha = 0.92f),
                    border = BorderStroke(1.dp, pal.border),
                    tonalElevation = 0.dp
                ) {
                    Text(
                        text = "\"${item.script}\"",
                        style = MaterialTheme.typography.bodySmall,
                        color = style.text,
                        modifier = Modifier.padding(10.dp)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = item.gentleTip,
                        style = MaterialTheme.typography.labelSmall,
                        color = pal.ink.copy(alpha = 0.85f),
                        modifier = Modifier.weight(1f).padding(end = 8.dp)
                    )
                    CairnSecondaryButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(item.script))
                            copiedId = item.id
                            onCopied("Copied \"${item.title}\"")
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .semantics {
                                contentDescription = "Copy ${item.title} script"
                            }
                    ) {
                        Icon(
                            imageVector = if (isCopied) CairnIcons.Check else CairnIcons.Copy,
                            contentDescription = null,
                            tint = if (isCopied) style.ok else style.text,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = if (isCopied) "Copied" else "Copy",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }
        }
    }
}
