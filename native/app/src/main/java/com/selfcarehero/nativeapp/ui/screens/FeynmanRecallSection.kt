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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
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
import com.selfcarehero.nativeapp.ui.*
import com.selfcarehero.nativeapp.ui.components.CairnCard
import com.selfcarehero.nativeapp.ui.components.CairnIcons
import com.selfcarehero.nativeapp.ui.components.CairnPrimaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSecondaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSectionTitle
import com.selfcarehero.nativeapp.ui.components.CairnSelectChip
import com.selfcarehero.nativeapp.ui.components.CairnStatPill
import com.selfcarehero.nativeapp.ui.components.CairnSunkenBox
import com.selfcarehero.nativeapp.ui.components.CairnTagBadge
import com.selfcarehero.nativeapp.ui.theme.CairnMonoFamily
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
    val statusPassColor = style.ok
    val statusWarnColor = style.warn
    val statusAlertColor = style.emberText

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
        CairnCard(contentPadding = PaddingValues(24.dp)) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CircularProgressIndicator(modifier = Modifier.size(30.dp), color = style.ember)
                Text(
                    text = "Loading recall deck...",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text
                )
                Text(
                    text = "Preparing your spaced recall queue and teach-back notes.",
                    style = MaterialTheme.typography.bodySmall,
                    color = style.text2
                )
            }
        }
        return
    }

    // 2. Vault Error state
    if (stateLoadError != null) {
        CairnCard(
            color = style.dangerSoft,
            borderColor = style.danger
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics { liveRegion = LiveRegionMode.Polite },
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Could not restore recall topics",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = style.danger,
                    modifier = Modifier.semantics { heading() }
                )
                Text(
                    text = stateLoadError,
                    style = MaterialTheme.typography.bodySmall,
                    color = style.text2
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    CairnPrimaryButton(
                        onClick = { viewModel.retryLoadState() },
                        containerColor = style.danger,
                        contentColor = style.onPrimary,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(CairnIcons.RefreshCw, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Retry")
                    }
                    CairnSecondaryButton(
                        onClick = onOpenBackups,
                        modifier = Modifier.weight(1f)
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
        CairnCard(borderColor = style.danger) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics { liveRegion = LiveRegionMode.Polite },
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Recall Studio Recovery",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = style.danger,
                    modifier = Modifier.semantics { heading() }
                )
                Text(err, style = MaterialTheme.typography.bodySmall, color = style.text2)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    CairnPrimaryButton(
                        onClick = { recoveryEpoch += 1 },
                        modifier = Modifier.weight(1f)
                    ) { Text("Retry Recovery") }
                    CairnSecondaryButton(
                        onClick = {
                            useCustomTopic = true
                            recoveryEpoch += 1
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("Quick Custom Topic") }
                }
            }
        }
        return
    }

    val (_, fullDeck, calibration) = deckBuildResult.getOrThrow()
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

    val learnPal = style.categoryPalette("learning")
    SanctuarySectionCard(
        title = "Feynman Recall Studio",
        categoryKey = "learning",
        icon = CairnIcons.Brain,
        actionLabel = if (showQuickCapture) "Close Capture" else "+ Capture Topic",
        onAction = { showQuickCapture = !showQuickCapture }
    ) {
        if (!isLowEnergy) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CairnStatPill(
                    label = "Deck Topics",
                    value = "${fullDeck.size}",
                    categoryKey = "learning",
                    modifier = Modifier.weight(1f)
                )
                CairnStatPill(
                    label = "Due Now",
                    value = "${statusCounts[RecallStatusFilter.DUE] ?: 0}",
                    categoryKey = "health",
                    modifier = Modifier.weight(1f)
                )
                CairnStatPill(
                    label = "Recalled",
                    value = "${statusCounts[RecallStatusFilter.COMPLETED] ?: 0}",
                    categoryKey = "joy",
                    modifier = Modifier.weight(1f)
                )
            }
        }
        if (isLowEnergy) {
            CairnCard(
                color = style.categoryPalette("rest").soft,
                borderColor = style.categoryPalette("rest").border,
                cornerRadius = style.controlCorner,
                contentPadding = PaddingValues(12.dp)
            ) {
                Text(
                    text = if (fullDeck.isEmpty()) {
                        "Low-Energy Recall Queue"
                    } else {
                        "Low-Energy Recall Queue (${visibleDeck.size} priority)"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = style.emberText,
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
                    color = style.text2
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    CairnSecondaryButton(
                        onClick = { showLowEnergyControls = !showLowEnergyControls },
                        isActive = showLowEnergyControls,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            if (showLowEnergyControls) "Calm Queue (3)" else "More controls (${fullDeck.size})",
                            fontSize = 12.sp
                        )
                    }
                    CairnSecondaryButton(
                        onClick = { viewModel.exitLowEnergyMode() }
                    ) {
                        Text("Full Mode", fontSize = 12.sp)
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
            CairnSelectChip(
                label = if (interleaveDeck) "Interleaved Deck" else "Ordered Deck",
                selected = interleaveDeck,
                onClick = { interleaveDeck = !interleaveDeck },
                categoryKey = "learning"
            )
            CairnSelectChip(
                label = "Quick Custom",
                selected = useCustomTopic,
                onClick = {
                    useCustomTopic = !useCustomTopic
                    revealed = false
                    difficulty = null
                },
                categoryKey = "deep-work"
            )
            if (nextDueTopic != null) {
                CairnSecondaryButton(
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
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text("Next due: ${nextDueTopic.title.take(18)}", fontSize = 12.sp, maxLines = 1)
                }
            }
        }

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
                    color = style.text2
                )
            }
        } else {
            if (!isLowEnergy || showLowEnergyControls) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    label = { Text("Search recall topics") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                CairnSectionTitle(
                    title = "Lifecycle Filter",
                    categoryKey = "learning",
                    icon = CairnIcons.SlidersHorizontal
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    RecallStatusFilter.entries.forEach { sf ->
                        val count = statusCounts[sf] ?: 0
                        val isSel = statusFilter == sf
                        val sfCategory = when (sf) {
                            RecallStatusFilter.DUE, RecallStatusFilter.NEEDS_REVIEW -> "health"
                            RecallStatusFilter.COMPLETED -> "joy"
                            RecallStatusFilter.LEARNING -> "deep-work"
                            else -> "learning"
                        }
                        CairnSelectChip(
                            label = "${sf.label} ($count)",
                            selected = isSel,
                            onClick = { selectedStatusFilterId = sf.id },
                            categoryKey = sfCategory,
                            modifier = Modifier.semantics {
                                role = Role.Tab
                                selected = isSel
                                stateDescription = "${sf.label}: $count topics"
                            }
                        )
                    }
                }

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    RecallCategoryFilter.entries.forEach { cf ->
                        val isSel = categoryFilter == cf
                        CairnSelectChip(
                            label = cf.label,
                            selected = isSel,
                            onClick = { selectedCategoryFilterId = cf.id },
                            categoryKey = "systems",
                            modifier = Modifier.semantics {
                                role = Role.Tab
                                selected = isSel
                            }
                        )
                    }
                }
            }

            when {
                fullDeck.isEmpty() -> {
                    CairnCard(
                        color = learnPal.soft.copy(alpha = 0.45f),
                        borderColor = learnPal.border,
                        contentPadding = PaddingValues(14.dp)
                    ) {
                        CairnSectionTitle(
                            title = "No recall topics captured yet",
                            subtitle = "Capture one concept with just a title to practice explain-in-own-words recall offline.",
                            categoryKey = "learning",
                            icon = CairnIcons.Sparkles
                        )
                        CairnPrimaryButton(
                            onClick = { showQuickCapture = true },
                            containerColor = learnPal.main,
                            contentColor = style.onEmber,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("+ Capture First Topic")
                        }
                    }
                }
                visibleDeck.isEmpty() -> {
                    CairnCard(
                        color = style.categoryPalette("rest").soft,
                        borderColor = style.categoryPalette("rest").border,
                        contentPadding = PaddingValues(14.dp)
                    ) {
                        Text(
                            text = "No topics match your current filter",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = style.text
                        )
                        CairnSecondaryButton(
                            onClick = {
                                selectedStatusFilterId = RecallStatusFilter.ALL.id
                                selectedCategoryFilterId = RecallCategoryFilter.ALL.id
                                searchQuery = ""
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Reset Filters")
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
                        fontFamily = CairnMonoFamily,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text2
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        visibleDeck.take(24).forEach { topic ->
                            val isSel = activeTopic?.id == topic.id
                            val topicCat = when (topic.status) {
                                RecallTopicStatus.NEEDS_REVIEW, RecallTopicStatus.DUE -> "health"
                                RecallTopicStatus.COMPLETED, RecallTopicStatus.RECALLED -> "joy"
                                else -> "learning"
                            }
                            CairnSelectChip(
                                label = "${topic.emoji} ${topic.title.take(22)} • ${topic.status.shortLabel}",
                                selected = isSel,
                                onClick = {
                                    selectedTopicId = topic.id
                                    revealed = false
                                    draftAnswer = ""
                                    missingPieceDraft = ""
                                    confidence = null
                                    difficulty = null
                                },
                                categoryKey = topicCat,
                                modifier = Modifier.semantics {
                                    role = Role.Tab
                                    selected = isSel
                                    stateDescription = "${topic.title}, ${topic.status.label}"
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
                RecallTopicStatus.DUE, RecallTopicStatus.NEWLY_CAPTURED -> style.emberText
                RecallTopicStatus.COMPLETED, RecallTopicStatus.RECALLED -> statusPassColor
                RecallTopicStatus.LEARNING -> statusWarnColor
            }

            HorizontalDivider(color = style.line)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "${activeTopic.emoji} ${activeTopic.title}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = style.text,
                        modifier = Modifier.semantics { heading() }
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        CairnTagBadge(
                            text = activeTopic.status.label,
                            tint = statusColor,
                            border = statusColor.copy(alpha = 0.35f)
                        )
                        Text(
                            text = "${activeTopic.categoryLabel} • ${activeTopic.sourceTypeLabel}",
                            style = MaterialTheme.typography.labelSmall,
                            color = style.text2
                        )
                    }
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
                            Icon(CairnIcons.Edit3, contentDescription = null, tint = style.text2, modifier = Modifier.size(18.dp))
                        }
                        if (activeTopic.status != RecallTopicStatus.COMPLETED) {
                            CairnSecondaryButton(
                                onClick = {
                                    haptic.performIfEnabled(style.hapticsEnabled, HapticFeedbackType.LongPress)
                                    viewModel.markFeynmanTopicMastered(activeTopic)
                                },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Icon(CairnIcons.Check, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Mastered", fontSize = 11.sp)
                            }
                        }
                    }
                }
            }

            // Next-Action Guidance Callout
            CairnCard(
                color = if (guidance.isUrgent) style.emberSoft else style.surfaceSunken,
                borderColor = if (guidance.isUrgent) style.ember.copy(alpha = 0.45f) else style.line,
                cornerRadius = style.controlCorner,
                contentPadding = PaddingValues(12.dp)
            ) {
                Text(
                    text = guidance.reviewStatusLabel,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = statusColor
                )
                Text(
                    text = "Next move: ${guidance.actionLabel}",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text
                )
                Text(
                    text = guidance.reason,
                    style = MaterialTheme.typography.labelSmall,
                    color = style.text2
                )
                val linkedFieldbook = appState.fieldbookGuides.orEmpty().firstOrNull { !it.archived && activeTopic.id in it.linkedFeynmanTopicIds }
                if (linkedFieldbook != null) {
                    Spacer(Modifier.size(4.dp))
                    CairnSecondaryButton(
                        onClick = { viewModel.openFieldbook(linkedFieldbook.id) },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(CairnIcons.BookOpen, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Open Fieldbook Guide: ${linkedFieldbook.title.take(26)}", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }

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
                    CairnSelectChip(
                        label = mode.shortLabel,
                        selected = isSel,
                        onClick = {
                            selectedModeId = mode.id.id
                            revealed = false
                        },
                        isEmberHighlight = true,
                        modifier = Modifier.semantics {
                            role = Role.Tab
                            selected = isSel
                        }
                    )
                }
                if (extraModesCount > 0) {
                    CairnSelectChip(
                        label = if (showMoreModes) "Fewer modes" else "More modes (+$extraModesCount)",
                        selected = showMoreModes,
                        onClick = { showMoreModes = !showMoreModes },
                        isEmberHighlight = true
                    )
                }
            }

            // Retrieval Prompt Card
            CairnSunkenBox(contentPadding = PaddingValues(12.dp)) {
                Text(
                    text = "${currentMode.label} • ${activeTopic.categoryLabel}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = style.emberText
                )
                Text(promptText, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = style.text)
                Text("Hint: ${currentMode.hint}", style = MaterialTheme.typography.labelSmall, color = style.text2)
                activeTopic.practicalNote?.let { note ->
                    Text(note, style = MaterialTheme.typography.labelSmall, color = style.emberText)
                }
            }

            // Step 1: Pre-reveal confidence (1..5)
            Text(
                text = "1. Confidence BEFORE revealing (1 = guessing, 5 = certain)",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = style.text2
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                (1..5).forEach { lvl ->
                    val isSel = confidence == lvl
                    CairnSelectChip(
                        label = "$lvl/5",
                        selected = isSel,
                        onClick = { confidence = lvl },
                        isEmberHighlight = true,
                        modifier = Modifier
                            .weight(1f)
                            .semantics {
                                role = Role.Button
                                selected = isSel
                                contentDescription = "Confidence $lvl out of 5"
                            }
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

            CairnPrimaryButton(
                onClick = {
                    haptic.performIfEnabled(style.hapticsEnabled, HapticFeedbackType.TextHandleMove)
                    revealed = true
                },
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

                CairnSunkenBox(
                    borderColor = style.lineStrong,
                    contentPadding = PaddingValues(12.dp),
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                ) {
                    Text(
                        text = feedback.referenceBanner,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = style.emberText
                    )
                    feedback.referenceText?.let { ref ->
                        Text(ref, style = MaterialTheme.typography.bodySmall, color = style.text)
                    }
                    if (!activeTopic.teachBackNote.isNullOrBlank() || !activeTopic.existingExplanation.isNullOrBlank()) {
                        HorizontalDivider(color = style.line)
                        activeTopic.existingExplanation?.let { prev ->
                            Text(
                                text = "Previous explanation: $prev",
                                style = MaterialTheme.typography.labelSmall,
                                color = style.text2
                            )
                        }
                        activeTopic.teachBackNote?.let { gap ->
                            Text(
                                text = "Saved missing piece note: $gap",
                                style = MaterialTheme.typography.labelSmall,
                                color = style.emberText
                            )
                        }
                    }
                    Text("Next move: ${feedback.specificMove}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium, color = style.text)
                    feedback.confidenceNotice?.let { notice ->
                        Text(notice, style = MaterialTheme.typography.labelSmall, color = statusWarnColor)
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

                Text(
                    text = "3. How did retrieval feel?",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text2
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("hard" to "Hard", "ok" to "Solid / OK", "easy" to "Easy").forEach { (id, lbl) ->
                        val isSel = difficulty == id
                        CairnSelectChip(
                            label = lbl,
                            selected = isSel,
                            onClick = { difficulty = if (difficulty == id) null else id },
                            isEmberHighlight = true,
                            modifier = Modifier
                                .weight(1f)
                                .semantics {
                                    role = Role.Button
                                    selected = isSel
                                }
                        )
                    }
                }

                Text(
                    text = "4. Schedule next review & save (+20 XP)",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text2
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FeynmanEngine.SIMPLE_REVIEW_OPTIONS.forEach { opt ->
                        CairnSecondaryButton(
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
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text("${opt.label} (${opt.intervalDays}d)", fontSize = 12.sp)
                        }
                    }
                }

                val suggestedSlot = remember(activeTopic.id) { FeynmanEngine.suggestNextRecallStartTime() }
                CairnSecondaryButton(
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
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(CairnIcons.Clock, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Add 15m Recall Block Today ($suggestedSlot)", fontSize = 12.sp)
                }
            }
        }

        if (!isLowEnergy || showLowEnergyControls) {
            HorizontalDivider(color = style.line)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val calColor = when (calibration.status) {
                    CalibrationStatus.WATCH_ILLUSION_OF_KNOWING -> statusWarnColor
                    CalibrationStatus.WELL_CALIBRATED -> statusPassColor
                    else -> style.emberText
                }
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        text = "Recall confidence check",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = calColor
                    )
                    Text(calibration.guidance, style = MaterialTheme.typography.bodySmall, color = style.text)
                }
                CairnSecondaryButton(
                    onClick = { showCalibrationDetails = !showCalibrationDetails },
                    isActive = showCalibrationDetails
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
                        color = style.text2
                    )
                } else {
                    recent.forEach { att ->
                        CairnSunkenBox(contentPadding = PaddingValues(10.dp)) {
                            Text(
                                text = "${att.topicTitle} • ${att.modeId.replace('_', ' ')}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = style.text
                            )
                            Text(
                                text = "Confidence ${att.confidence ?: "-"}/5 • Effort: ${att.difficulty ?: "-"} • Next: ${att.nextReviewDate ?: "-"}",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = CairnMonoFamily,
                                color = style.text2
                            )
                        }
                    }
                }
                Text(
                    text = "Tip: Mixing related topics makes practice stick better, and comparing your confidence with your actual recall keeps blind spots visible.",
                    style = MaterialTheme.typography.labelSmall,
                    color = style.text2
                )
            }
        }
    }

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
    val style = LocalSanctuaryStyle.current
    var title by rememberSaveable { mutableStateOf("") }
    var categoryIdRaw by rememberSaveable { mutableStateOf(RecallCaptureCategoryId.CONCEPT.id) }
    var prompt by rememberSaveable { mutableStateOf("") }
    var reference by rememberSaveable { mutableStateOf("") }
    var validationError by rememberSaveable { mutableStateOf<String?>(null) }

    val selectedCat = RecallCaptureCategoryId.entries.firstOrNull { it.id == categoryIdRaw }
        ?: RecallCaptureCategoryId.CONCEPT

    CairnSunkenBox(
        borderColor = style.lineStrong,
        contentPadding = PaddingValues(14.dp)
    ) {
        Text(
            text = "Quick capture for recall",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = style.text2,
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
                color = style.danger,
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
                CairnSelectChip(
                    label = "${cat.emoji} ${cat.label}",
                    selected = isSel,
                    onClick = { categoryIdRaw = cat.id },
                    isEmberHighlight = true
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
            CairnSecondaryButton(
                onClick = onCancel,
                modifier = Modifier.weight(1f)
            ) { Text("Cancel") }
            CairnPrimaryButton(
                onClick = {
                    val check = FeynmanEngine.validateQuickCaptureInput(title, reference, prompt)
                    if (!check.valid) {
                        validationError = check.error
                    } else {
                        onSave(title, selectedCat, reference, prompt)
                    }
                },
                modifier = Modifier.weight(1f)
            ) { Text("Save & Practice") }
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
    val style = LocalSanctuaryStyle.current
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
                    text = "Edit Recall Topic",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = style.text,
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
                        color = style.danger,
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
                            CairnSelectChip(
                                label = "${cat.emoji} ${cat.label}",
                                selected = isSel,
                                onClick = { selectedCatId = cat.id },
                                isEmberHighlight = true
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
                            CairnSelectChip(
                                label = catLabel,
                                selected = isSel,
                                onClick = { learnCategory = catId },
                                isEmberHighlight = true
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
                    CairnSecondaryButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f)
                    ) { Text("Cancel") }
                    CairnPrimaryButton(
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
                        modifier = Modifier.weight(1f)
                    ) { Text("Save Changes") }
                }
            }
        }
    }
}
