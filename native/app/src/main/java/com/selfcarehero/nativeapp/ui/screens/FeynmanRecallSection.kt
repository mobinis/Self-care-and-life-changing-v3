package com.selfcarehero.nativeapp.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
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
import com.selfcarehero.nativeapp.domain.CalibrationStatus
import com.selfcarehero.nativeapp.domain.DateTimeUtils
import com.selfcarehero.nativeapp.domain.FeynmanDeckTopic
import com.selfcarehero.nativeapp.domain.FeynmanEngine
import com.selfcarehero.nativeapp.domain.FeynmanPromptModeId
import com.selfcarehero.nativeapp.domain.QuickCreateBlockInput
import com.selfcarehero.nativeapp.domain.QuickPlacement
import com.selfcarehero.nativeapp.domain.RecallCaptureCategoryId
import com.selfcarehero.nativeapp.domain.RecallCategoryFilter
import com.selfcarehero.nativeapp.domain.RecallStatusFilter
import com.selfcarehero.nativeapp.domain.RecallTopicStatus
import com.selfcarehero.nativeapp.ui.SanctuaryViewModel
import com.selfcarehero.nativeapp.ui.theme.CairnFocusOrangeDeep
import com.selfcarehero.nativeapp.ui.theme.CairnStatusPass
import com.selfcarehero.nativeapp.ui.theme.CairnStatusWarn
import com.selfcarehero.nativeapp.ui.theme.InkEmberDarkEmberText
import com.selfcarehero.nativeapp.ui.theme.InkEmberDarkOk
import com.selfcarehero.nativeapp.ui.theme.InkEmberDarkWarn
import com.selfcarehero.nativeapp.ui.theme.LocalSanctuaryStyle
import com.selfcarehero.nativeapp.ui.theme.performIfEnabled

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FeynmanRecallHubSection(
    appState: AppState,
    viewModel: SanctuaryViewModel,
    isStateLoading: Boolean,
    stateLoadError: String?,
    onOpenBackups: () -> Unit
) {
    val today = DateTimeUtils.todayStr()
    val style = LocalSanctuaryStyle.current
    val haptic = LocalHapticFeedback.current
    val isLowEnergy = appState.lowEnergyMode || appState.mvdModeEnabled == true
    val isDarkSurface = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val statusPassColor = if (isDarkSurface) InkEmberDarkOk else CairnStatusPass
    val statusWarnColor = if (isDarkSurface) InkEmberDarkWarn else CairnStatusWarn
    val statusAlertColor = if (isDarkSurface) InkEmberDarkEmberText else CairnFocusOrangeDeep

    var recoveryEpoch by rememberSaveable { mutableIntStateOf(0) }
    var showLowEnergyControls by rememberSaveable { mutableStateOf(false) }
    var showQuickCapture by rememberSaveable { mutableStateOf(false) }
    var showCalibrationDetails by rememberSaveable { mutableStateOf(false) }
    var editingTopicId by rememberSaveable { mutableStateOf<String?>(null) }

    var interleaveDeck by rememberSaveable { mutableStateOf(true) }
    var showMoreModes by rememberSaveable { mutableStateOf(false) }
    var useCustomTopic by rememberSaveable { mutableStateOf(false) }
    var customTopicTitle by rememberSaveable { mutableStateOf("") }
    var customTopicRef by rememberSaveable { mutableStateOf("") }

    var selectedStatusFilterId by rememberSaveable { mutableStateOf(RecallStatusFilter.ALL.id) }
    var selectedCategoryFilterId by rememberSaveable { mutableStateOf(RecallCategoryFilter.ALL.id) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedTopicId by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedModeId by rememberSaveable { mutableStateOf(FeynmanPromptModeId.EXPLAIN_SIMPLY.id) }

    var confidence by rememberSaveable { mutableStateOf<Int?>(null) }
    var draftAnswer by rememberSaveable { mutableStateOf("") }
    var missingPieceDraft by rememberSaveable { mutableStateOf("") }
    var revealed by rememberSaveable { mutableStateOf(false) }
    var difficulty by rememberSaveable { mutableStateOf<String?>(null) }

    // 1. Loading state
    if (isStateLoading && stateLoadError == null) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp)
                    .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CircularProgressIndicator(modifier = Modifier.size(30.dp))
                Text(
                    text = "Loading recall deck...",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Preparing your spaced recall queue and teach-back notes.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        return
    }

    // 2. Vault Error state
    if (stateLoadError != null) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.errorContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
                    .semantics { liveRegion = LiveRegionMode.Polite },
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Could not restore recall topics",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.semantics { heading() }
                )
                Text(
                    text = stateLoadError,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { viewModel.retryLoadState() },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Retry")
                    }
                    OutlinedButton(
                        onClick = onOpenBackups,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Text("Open Backups")
                    }
                }
            }
        }
        return
    }

    // 3. Safe deck build with error recovery
    val statusFilter = RecallStatusFilter.entries.firstOrNull { it.id == selectedStatusFilterId } ?: RecallStatusFilter.ALL
    val categoryFilter = RecallCategoryFilter.entries.firstOrNull { it.id == selectedCategoryFilterId } ?: RecallCategoryFilter.ALL

    val deckBuildResult = remember(appState.learnedItems, appState.learnStack, appState.recallAttempts, today, interleaveDeck, recoveryEpoch) {
        runCatching {
            val baseDeck = FeynmanEngine.buildFeynmanTopicDeck(
                learnedItems = appState.learnedItems.orEmpty(),
                learnStack = appState.learnStack,
                recallAttempts = appState.recallAttempts.orEmpty(),
                localDateStr = today
            )
            val ordered = if (interleaveDeck) FeynmanEngine.interleaveTopicDeck(baseDeck) else baseDeck
            val calibration = FeynmanEngine.computeMetacognitiveCalibration(appState.recallAttempts.orEmpty())
            Triple(baseDeck, ordered, calibration)
        }
    }

    if (deckBuildResult.isFailure) {
        val err = deckBuildResult.exceptionOrNull()?.message ?: "Unexpected error assembling your recall deck."
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
                    .semantics { liveRegion = LiveRegionMode.Polite },
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Recall Studio Recovery",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.semantics { heading() }
                )
                Text(err, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { recoveryEpoch += 1 },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) { Text("Retry Recovery") }
                    OutlinedButton(
                        onClick = {
                            useCustomTopic = true
                            recoveryEpoch += 1
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) { Text("Quick Custom Topic") }
                }
            }
        }
        return
    }

    val (rawDeck, fullDeck, calibration) = deckBuildResult.getOrThrow()
    val statusCounts = remember(fullDeck) { FeynmanEngine.getRecallStatusCounts(fullDeck) }
    val filteredDeck = remember(fullDeck, statusFilter, categoryFilter, searchQuery) {
        FeynmanEngine.filterFeynmanDeck(
            topics = fullDeck,
            statusFilter = statusFilter,
            categoryFilter = categoryFilter,
            searchQuery = searchQuery
        )
    }
    val visibleDeck = remember(fullDeck, filteredDeck, isLowEnergy, showLowEnergyControls) {
        if (isLowEnergy && !showLowEnergyControls) {
            FeynmanEngine.getLowEnergyRecallDeck(fullDeck, maxItems = 3)
        } else {
            filteredDeck
        }
    }

    val activeTopic = remember(visibleDeck, fullDeck, selectedTopicId, useCustomTopic, customTopicTitle, customTopicRef) {
        if (useCustomTopic) {
            FeynmanEngine.buildCustomFeynmanTopic(customTopicTitle, customTopicRef, id = "custom_studio")
        } else {
            visibleDeck.firstOrNull { it.id == selectedTopicId }
                ?: fullDeck.firstOrNull { it.id == selectedTopicId }
                ?: visibleDeck.firstOrNull()
        }
    }

    val currentModeId = FeynmanPromptModeId.fromId(selectedModeId)
    val currentMode = FeynmanEngine.getFeynmanPromptMode(currentModeId)
    val promptText = activeTopic?.let { t ->
        t.customPrompt?.takeIf { currentModeId == FeynmanPromptModeId.DEFINITION }
            ?: FeynmanEngine.buildFeynmanPromptText(currentModeId, t.title)
    } ?: "Choose or capture a topic below to begin active recall."

    val nextDueTopic = remember(fullDeck, activeTopic?.id) {
        fullDeck.firstOrNull {
            it.id != activeTopic?.id &&
                (it.status == RecallTopicStatus.NEEDS_REVIEW ||
                    it.status == RecallTopicStatus.DUE ||
                    it.status == RecallTopicStatus.NEWLY_CAPTURED)
        }
    }

    // Main Card Container
    SanctuarySectionCard(
        title = "FEYNMAN RECALL STUDIO",
        actionLabel = if (showQuickCapture) "Close Capture" else "+ Capture Topic",
        onAction = { showQuickCapture = !showQuickCapture }
    ) {
        // Low-Energy Mode Calm Banner
        if (isLowEnergy) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.secondaryContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = if (fullDeck.isEmpty()) {
                            "Low-Energy Recall Queue"
                        } else {
                            "Low-Energy Recall Queue (${visibleDeck.size} priority)"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        text = when {
                            fullDeck.isEmpty() ->
                                "Calm Low-Energy view active. Capture one concept to start gentle retrieval."
                            visibleDeck.size == 1 ->
                                "Showing your single highest-priority topic for calm retrieval. One honest sentence is plenty."
                            else ->
                                "Showing the ${visibleDeck.size} highest-priority topics for calm retrieval. One honest sentence is plenty."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { showLowEnergyControls = !showLowEnergyControls },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                        ) {
                            Text(
                                if (showLowEnergyControls) "Calm Queue (3)" else "More controls (${fullDeck.size})",
                                fontSize = 12.sp
                            )
                        }
                        OutlinedButton(
                            onClick = { viewModel.exitLowEnergyMode() },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                        ) {
                            Text("Full Mode", fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        // Quick Action Row: Deck Mode + Custom Topic + Next Due Jump
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FilterChip(
                selected = interleaveDeck,
                onClick = { interleaveDeck = !interleaveDeck },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .semantics {
                        role = Role.Button
                        selected = interleaveDeck
                    },
                label = { Text(if (interleaveDeck) "Interleaved Deck" else "Ordered Deck", fontSize = 12.sp) }
            )
            FilterChip(
                selected = useCustomTopic,
                onClick = {
                    useCustomTopic = !useCustomTopic
                    revealed = false
                    difficulty = null
                },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .semantics {
                        role = Role.Button
                        selected = useCustomTopic
                    },
                label = { Text("Quick Custom", fontSize = 12.sp) }
            )
            if (nextDueTopic != null) {
                OutlinedButton(
                    onClick = {
                        haptic.performIfEnabled(style.hapticsEnabled, HapticFeedbackType.TextHandleMove)
                        useCustomTopic = false
                        selectedTopicId = nextDueTopic.id
                        draftAnswer = ""
                        missingPieceDraft = ""
                        revealed = false
                        confidence = null
                        difficulty = null
                    },
                    modifier = Modifier.heightIn(min = 48.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text("Next due: ${nextDueTopic.title.take(18)}", fontSize = 12.sp, maxLines = 1)
                }
            }
        }

        // Minimal-Friction Quick Capture Form
        if (showQuickCapture) {
            QuickCaptureRecallCard(
                onCancel = { showQuickCapture = false },
                onSave = { title, catId, ref, prompt ->
                    val newId = viewModel.quickCaptureFeynmanTopic(
                        title = title,
                        categoryId = catId,
                        referenceAnswer = ref,
                        promptQuestion = prompt
                    )
                    if (newId != null) {
                        haptic.performIfEnabled(style.hapticsEnabled, HapticFeedbackType.LongPress)
                        useCustomTopic = false
                        selectedStatusFilterId = RecallStatusFilter.ALL.id
                        selectedCategoryFilterId = RecallCategoryFilter.ALL.id
                        searchQuery = ""
                        selectedTopicId = newId
                        draftAnswer = ""
                        missingPieceDraft = ""
                        revealed = false
                        confidence = null
                        difficulty = null
                        showQuickCapture = false
                    }
                }
            )
        }

        // Custom Quick Topic Inputs
        if (useCustomTopic) {
            OutlinedTextField(
                value = customTopicTitle,
                onValueChange = {
                    customTopicTitle = it
                    revealed = false
                },
                label = { Text("Custom Topic / Concept") },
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
            if (customTopicTitle.isBlank()) {
                Text(
                    text = "Type a custom concept title above to start an immediate retrieval prompt.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            // Filters & Search (hidden by default in Low-Energy mode unless expanded)
            if (!isLowEnergy || showLowEnergyControls) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    label = { Text("Search recall topics") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = "LIFECYCLE FILTER",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.semantics { heading() }
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    RecallStatusFilter.entries.forEach { sf ->
                        val count = statusCounts[sf] ?: 0
                        val isSel = statusFilter == sf
                        FilterChip(
                            selected = isSel,
                            onClick = { selectedStatusFilterId = sf.id },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .semantics {
                                    role = Role.Tab
                                    selected = isSel
                                    stateDescription = "${sf.label}: $count topics"
                                },
                            label = { Text("${sf.label} ($count)", fontSize = 12.sp) }
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    RecallCategoryFilter.entries.forEach { cf ->
                        val isSel = categoryFilter == cf
                        FilterChip(
                            selected = isSel,
                            onClick = { selectedCategoryFilterId = cf.id },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .semantics {
                                    role = Role.Tab
                                    selected = isSel
                                },
                            label = { Text(cf.label, fontSize = 12.sp) }
                        )
                    }
                }
            }

            // Deck Topic Switcher or Empty / Filtered-Empty State
            when {
                fullDeck.isEmpty() -> {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "No recall topics captured yet",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.semantics { heading() }
                            )
                            Text(
                                text = "Capture one concept with just a title to practice explain-in-own-words recall offline.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(
                                onClick = { showQuickCapture = true },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                            ) {
                                Text("+ Capture First Topic")
                            }
                        }
                    }
                }
                visibleDeck.isEmpty() -> {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "No topics match your current filter",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            OutlinedButton(
                                onClick = {
                                    selectedStatusFilterId = RecallStatusFilter.ALL.id
                                    selectedCategoryFilterId = RecallCategoryFilter.ALL.id
                                    searchQuery = ""
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                            ) {
                                Text("Reset Filters")
                            }
                        }
                    }
                }
                else -> {
                    Text(
                        text = if (isLowEnergy && !showLowEnergyControls) {
                            "Priority topics (${visibleDeck.size} of ${fullDeck.size})"
                        } else {
                            "Deck (${visibleDeck.size} shown • ${statusCounts[RecallStatusFilter.DUE] ?: 0} due)"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        visibleDeck.take(24).forEach { topic ->
                            val isSel = activeTopic?.id == topic.id
                            FilterChip(
                                selected = isSel,
                                onClick = {
                                    selectedTopicId = topic.id
                                    revealed = false
                                    draftAnswer = ""
                                    missingPieceDraft = ""
                                    confidence = null
                                    difficulty = null
                                },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .semantics {
                                        role = Role.Tab
                                        selected = isSel
                                        stateDescription = "${topic.title}, ${topic.status.label}"
                                    },
                                label = {
                                    Text(
                                        "${topic.emoji} ${topic.title.take(22)} • ${topic.status.shortLabel}",
                                        fontSize = 12.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }

        // Active Topic Workspace
        if (activeTopic != null && (!useCustomTopic || customTopicTitle.isNotBlank())) {
            val guidance = remember(activeTopic, today) {
                FeynmanEngine.getRecallNextActionGuidance(activeTopic, today)
            }
            val statusColor = when (activeTopic.status) {
                RecallTopicStatus.NEEDS_REVIEW -> statusAlertColor
                RecallTopicStatus.DUE, RecallTopicStatus.NEWLY_CAPTURED -> MaterialTheme.colorScheme.primary
                RecallTopicStatus.COMPLETED -> statusPassColor
                RecallTopicStatus.RECALLED -> statusPassColor
                RecallTopicStatus.LEARNING -> statusWarnColor
            }

            HorizontalDivider()

            // Active Topic Header + Edit + Mark Mastered
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "${activeTopic.emoji} ${activeTopic.title}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        text = "${activeTopic.categoryLabel} • ${activeTopic.sourceTypeLabel} • ${activeTopic.status.label}",
                        style = MaterialTheme.typography.labelSmall,
                        color = statusColor,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                if (activeTopic.source != "custom") {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { editingTopicId = activeTopic.id },
                            modifier = Modifier
                                .size(48.dp)
                                .semantics {
                                    role = Role.Button
                                    contentDescription = "Edit ${activeTopic.title}"
                                }
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                        if (activeTopic.status != RecallTopicStatus.COMPLETED) {
                            OutlinedButton(
                                onClick = {
                                    haptic.performIfEnabled(style.hapticsEnabled, HapticFeedbackType.LongPress)
                                    viewModel.markFeynmanTopicMastered(activeTopic)
                                },
                                modifier = Modifier.heightIn(min = 48.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Mastered", fontSize = 11.sp)
                            }
                        }
                    }
                }
            }

            // Next-Action Guidance Callout
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (guidance.isUrgent) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, if (guidance.isUrgent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = guidance.reviewStatusLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = statusColor
                    )
                    Text(
                        text = "Next move: ${guidance.actionLabel}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = guidance.reason,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // 18 Prompt Modes (Core Recommended + 1-tap Teach-back + Expandable More)
            val coreModes = remember {
                val teachBack = FeynmanEngine.getFeynmanPromptMode(FeynmanPromptModeId.TEACH_BACK)
                if (FeynmanEngine.RECOMMENDED_FEYNMAN_MODES.any { it.id == FeynmanPromptModeId.TEACH_BACK }) {
                    FeynmanEngine.RECOMMENDED_FEYNMAN_MODES
                } else {
                    listOf(FeynmanEngine.RECOMMENDED_FEYNMAN_MODES.first(), teachBack) +
                        FeynmanEngine.RECOMMENDED_FEYNMAN_MODES.drop(1)
                }
            }
            val extraModesCount = (FeynmanEngine.FEYNMAN_PROMPT_MODES.size - coreModes.size).coerceAtLeast(0)
            val modesToShow = if (showMoreModes) FeynmanEngine.FEYNMAN_PROMPT_MODES else coreModes
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                modesToShow.forEach { mode ->
                    val isSel = currentModeId == mode.id
                    FilterChip(
                        selected = isSel,
                        onClick = {
                            selectedModeId = mode.id.id
                            revealed = false
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .semantics {
                                role = Role.Tab
                                selected = isSel
                            },
                        label = { Text(mode.shortLabel, fontSize = 12.sp) }
                    )
                }
                if (extraModesCount > 0) {
                    FilterChip(
                        selected = showMoreModes,
                        onClick = { showMoreModes = !showMoreModes },
                        modifier = Modifier.heightIn(min = 48.dp),
                        label = {
                            Text(
                                if (showMoreModes) "Fewer modes" else "More modes (+$extraModesCount)",
                                fontSize = 12.sp
                            )
                        }
                    )
                }
            }

            // Retrieval Prompt Card
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "${currentMode.label} • ${activeTopic.categoryLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(promptText, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                    Text("Hint: ${currentMode.hint}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    activeTopic.practicalNote?.let { note ->
                        Text(note, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }

            // Step 1: Pre-reveal confidence (1..5)
            Text(
                text = "1. Confidence BEFORE revealing (1 = guessing, 5 = certain)",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                (1..5).forEach { lvl ->
                    val isSel = confidence == lvl
                    FilterChip(
                        selected = isSel,
                        onClick = { confidence = lvl },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .semantics {
                                role = Role.Button
                                selected = isSel
                                contentDescription = "Confidence $lvl out of 5"
                            },
                        label = { Text("$lvl/5", fontSize = 12.sp) }
                    )
                }
            }

            // Step 2: Explain in your own words
            OutlinedTextField(
                value = draftAnswer,
                onValueChange = { draftAnswer = it },
                label = { Text("2. Explain in your own words before revealing") },
                supportingText = {
                    Text(
                        if (draftAnswer.isBlank()) "Even two rough phrases strengthens active retrieval."
                        else "${draftAnswer.trim().split(Regex("\\s+")).size} words drafted",
                        style = MaterialTheme.typography.labelSmall
                    )
                },
                minLines = 3,
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = {
                    haptic.performIfEnabled(style.hapticsEnabled, HapticFeedbackType.TextHandleMove)
                    revealed = true
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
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

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics { liveRegion = LiveRegionMode.Polite }
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = feedback.referenceBanner,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        feedback.referenceText?.let { ref ->
                            Text(ref, style = MaterialTheme.typography.bodySmall)
                        }
                        if (!activeTopic.teachBackNote.isNullOrBlank() || !activeTopic.existingExplanation.isNullOrBlank()) {
                            HorizontalDivider()
                            activeTopic.existingExplanation?.let { prev ->
                                Text(
                                    text = "Previous explanation: $prev",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            activeTopic.teachBackNote?.let { gap ->
                                Text(
                                    text = "Saved missing piece note: $gap",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        Text("Next move: ${feedback.specificMove}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                        feedback.confidenceNotice?.let { notice ->
                            Text(notice, style = MaterialTheme.typography.labelSmall, color = statusWarnColor)
                        }
                    }
                }

                if (activeTopic.source == "learnStack") {
                    OutlinedTextField(
                        value = missingPieceDraft,
                        onValueChange = { missingPieceDraft = it },
                        label = { Text("Teach-back missing piece (saved to topic note, optional)") },
                        supportingText = {
                            Text(
                                "Refine gaps after comparing. Leave blank to keep existing note.",
                                style = MaterialTheme.typography.labelSmall
                            )
                        },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Step 3: Difficulty
                Text(
                    text = "3. How did retrieval feel?",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("hard" to "Hard", "ok" to "Solid / OK", "easy" to "Easy").forEach { (id, lbl) ->
                        val isSel = difficulty == id
                        FilterChip(
                            selected = isSel,
                            onClick = { difficulty = if (difficulty == id) null else id },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .semantics {
                                    role = Role.Button
                                    selected = isSel
                                },
                            label = { Text(lbl, fontSize = 12.sp) }
                        )
                    }
                }

                // Step 4: Save & Schedule Next Review
                Text(
                    text = "4. Schedule next review & save (+20 XP)",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FeynmanEngine.SIMPLE_REVIEW_OPTIONS.forEach { opt ->
                        OutlinedButton(
                            onClick = {
                                haptic.performIfEnabled(style.hapticsEnabled, HapticFeedbackType.LongPress)
                                viewModel.recordFeynmanRecallAttempt(
                                    topic = activeTopic,
                                    modeId = currentModeId,
                                    prompt = promptText,
                                    userAnswer = draftAnswer,
                                    confidence = confidence,
                                    difficulty = difficulty,
                                    reviewChoice = opt,
                                    missingPieceNote = missingPieceDraft
                                )
                                draftAnswer = ""
                                missingPieceDraft = ""
                                revealed = false
                                confidence = null
                                difficulty = null
                                if (nextDueTopic != null) {
                                    selectedTopicId = nextDueTopic.id
                                }
                            },
                            modifier = Modifier.heightIn(min = 48.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text("${opt.label} (${opt.intervalDays}d)", fontSize = 12.sp)
                        }
                    }
                }

                // Optional 1-tap Time Block scheduling
                val suggestedSlot = remember(activeTopic.id) { FeynmanEngine.suggestNextRecallStartTime() }
                OutlinedButton(
                    onClick = {
                        viewModel.quickCreateTimeBlock(
                            QuickCreateBlockInput(
                                title = "Feynman Recall: ${activeTopic.title.take(36)}",
                                date = today,
                                durationMinutes = 15,
                                placement = QuickPlacement.SPECIFIC_TIME,
                                startTime = suggestedSlot,
                                category = "learning",
                                energy = "medium",
                                reminderEnabled = false,
                                hardAlarmEnabled = false
                            )
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Add 15m Recall Block Today ($suggestedSlot)", fontSize = 12.sp)
                }
            }
        }

        // Secondary Evidence & Calibration Disclosure (collapsed in Low-Energy mode)
        if (!isLowEnergy || showLowEnergyControls) {
            HorizontalDivider()
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val calColor = when (calibration.status) {
                    CalibrationStatus.WATCH_ILLUSION_OF_KNOWING -> statusWarnColor
                    CalibrationStatus.WELL_CALIBRATED -> statusPassColor
                    else -> MaterialTheme.colorScheme.primary
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "METACOGNITIVE CALIBRATION (DUNLOSKY ET AL., 2013)",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = calColor
                    )
                    Text(calibration.guidance, style = MaterialTheme.typography.bodySmall)
                }
                OutlinedButton(
                    onClick = { showCalibrationDetails = !showCalibrationDetails },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(if (showCalibrationDetails) "Hide Log" else "Recent (${appState.recallAttempts.orEmpty().size})", fontSize = 11.sp)
                }
            }

            if (showCalibrationDetails) {
                val recent = remember(appState.recallAttempts) {
                    FeynmanEngine.selectRecentRecallAttempts(appState.recallAttempts.orEmpty(), limit = 5)
                }
                if (recent.isEmpty()) {
                    Text(
                        text = "Complete your first recall attempt to build local calibration history.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    recent.forEach { att ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "${att.topicTitle} • ${att.modeId.replace('_', ' ')}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Confidence ${att.confidence ?: "-"}/5 • Effort: ${att.difficulty ?: "-"} • Next: ${att.nextReviewDate ?: "-"}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
                Text(
                    text = "Evidence note: Interleaving distinct concepts strengthens discrimination (Rohrer & Taylor, 2007), while matching confidence with actual recall guards against fluency illusions (Dunlosky et al., 2013).",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    // In-Place Topic Edit Modal (ID persisted via rememberSaveable across rotation/process death)
    val editingTopic = remember(editingTopicId, fullDeck) {
        editingTopicId?.let { id -> fullDeck.firstOrNull { it.id == id } }
    }
    editingTopic?.let { topic ->
        EditRecallTopicDialog(
            topic = topic,
            onDismiss = { editingTopicId = null },
            onSave = { title, catId, learnCat, refOrSummary, promptOrWhy ->
                val ok = viewModel.updateFeynmanTopic(
                    topicId = topic.id,
                    source = topic.source,
                    title = title,
                    categoryId = catId,
                    learnStackCategory = learnCat,
                    referenceOrSummary = refOrSummary,
                    promptOrWhy = promptOrWhy
                )
                if (ok) {
                    editingTopicId = null
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun QuickCaptureRecallCard(
    onCancel: () -> Unit,
    onSave: (title: String, categoryId: RecallCaptureCategoryId, reference: String, prompt: String) -> Unit
) {
    var title by rememberSaveable { mutableStateOf("") }
    var categoryIdRaw by rememberSaveable { mutableStateOf(RecallCaptureCategoryId.CONCEPT.id) }
    var prompt by rememberSaveable { mutableStateOf("") }
    var reference by rememberSaveable { mutableStateOf("") }
    var validationError by rememberSaveable { mutableStateOf<String?>(null) }

    val selectedCat = RecallCaptureCategoryId.entries.firstOrNull { it.id == categoryIdRaw }
        ?: RecallCaptureCategoryId.CONCEPT

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "QUICK CAPTURE FOR RECALL",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.semantics { heading() }
            )
            OutlinedTextField(
                value = title,
                onValueChange = {
                    title = it
                    validationError = null
                },
                label = { Text("Concept title (required)") },
                isError = validationError != null,
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            validationError?.let { err ->
                Text(
                    text = err,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                )
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                RecallCaptureCategoryId.entries.forEach { cat ->
                    val isSel = cat == selectedCat
                    FilterChip(
                        selected = isSel,
                        onClick = { categoryIdRaw = cat.id },
                        modifier = Modifier.heightIn(min = 48.dp),
                        label = { Text("${cat.emoji} ${cat.label}", fontSize = 11.sp) }
                    )
                }
            }
            OutlinedTextField(
                value = prompt,
                onValueChange = { prompt = it },
                label = { Text("Prompt question (optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = reference,
                onValueChange = { reference = it },
                label = { Text("Reference explanation (optional)") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = onCancel,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                ) { Text("Cancel") }
                Button(
                    onClick = {
                        val check = FeynmanEngine.validateQuickCaptureInput(title, reference, prompt)
                        if (!check.valid) {
                            validationError = check.error
                        } else {
                            onSave(title, selectedCat, reference, prompt)
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                ) { Text("Save & Practice") }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditRecallTopicDialog(
    topic: FeynmanDeckTopic,
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        categoryId: RecallCaptureCategoryId?,
        learnStackCategory: String?,
        referenceOrSummary: String,
        promptOrWhy: String
    ) -> Unit
) {
    val initialCat = remember(topic.id) {
        when (topic.categoryKey) {
            RecallCategoryFilter.BIAS -> RecallCaptureCategoryId.BIAS
            RecallCategoryFilter.COMMUNICATION -> RecallCaptureCategoryId.COMMUNICATION
            RecallCategoryFilter.SELFHELP -> RecallCaptureCategoryId.SELFHELP
            RecallCategoryFilter.READING -> if (topic.sourceType == "video") RecallCaptureCategoryId.VIDEO else RecallCaptureCategoryId.READING
            else -> RecallCaptureCategoryId.CONCEPT
        }
    }
    var title by rememberSaveable(topic.id) { mutableStateOf(topic.title) }
    var selectedCatId by rememberSaveable(topic.id) { mutableStateOf(initialCat.id) }
    var learnCategory by rememberSaveable(topic.id) { mutableStateOf(topic.category) }
    var referenceOrSummary by rememberSaveable(topic.id) { mutableStateOf(topic.referenceAnswer.orEmpty()) }
    var promptOrWhy by rememberSaveable(topic.id) {
        mutableStateOf(
            if (topic.source == "learnedItems") topic.customPrompt.orEmpty()
            else topic.practicalNote.orEmpty()
        )
    }
    var validationError by rememberSaveable(topic.id) { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Edit Recall Topic",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.semantics { heading() }
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it
                        validationError = null
                    },
                    label = { Text("Concept Title") },
                    isError = validationError != null,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                validationError?.let { err ->
                    Text(
                        text = err,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                    )
                }

                if (topic.source == "learnedItems") {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        RecallCaptureCategoryId.entries.forEach { cat ->
                            val isSel = cat.id == selectedCatId
                            FilterChip(
                                selected = isSel,
                                onClick = { selectedCatId = cat.id },
                                modifier = Modifier.heightIn(min = 48.dp),
                                label = { Text("${cat.emoji} ${cat.label}", fontSize = 11.sp) }
                            )
                        }
                    }
                } else {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val learnStackCategoryChoices = listOf(
                            "concept" to "Concept",
                            "bias" to "Cognitive Bias",
                            "communication" to "Communication",
                            "selfhelp" to "Self-Help",
                            "islamic" to "Wisdom",
                            "affirmation" to "Affirmation",
                            "custom" to "Custom"
                        )
                        learnStackCategoryChoices.forEach { (catId, catLabel) ->
                            val isSel = learnCategory.equals(catId, ignoreCase = true)
                            FilterChip(
                                selected = isSel,
                                onClick = { learnCategory = catId },
                                modifier = Modifier.heightIn(min = 48.dp),
                                label = { Text(catLabel, fontSize = 11.sp) }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = promptOrWhy,
                    onValueChange = { promptOrWhy = it },
                    label = {
                        Text(if (topic.source == "learnedItems") "Custom Recall Prompt" else "Why It Matters")
                    },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = referenceOrSummary,
                    onValueChange = { referenceOrSummary = it },
                    label = {
                        Text(if (topic.source == "learnedItems") "Reference Explanation" else "Core Summary")
                    },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) { Text("Cancel") }
                    Button(
                        onClick = {
                            val check = FeynmanEngine.validateQuickCaptureInput(title, referenceOrSummary, promptOrWhy)
                            if (!check.valid) {
                                validationError = check.error
                            } else {
                                val catObj = RecallCaptureCategoryId.entries.firstOrNull { it.id == selectedCatId }
                                onSave(
                                    title,
                                    if (topic.source == "learnedItems") catObj else null,
                                    if (topic.source == "learnStack") learnCategory else null,
                                    referenceOrSummary,
                                    promptOrWhy
                                )
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) { Text("Save Changes") }
                }
            }
        }
    }
}
