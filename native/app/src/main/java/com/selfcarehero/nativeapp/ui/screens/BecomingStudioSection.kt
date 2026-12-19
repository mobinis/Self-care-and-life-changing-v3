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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.BecomingEngine
import com.selfcarehero.nativeapp.domain.BecomingPathway
import com.selfcarehero.nativeapp.domain.BecomingPractice
import com.selfcarehero.nativeapp.domain.BecomingRehearsalScript
import com.selfcarehero.nativeapp.domain.BecomingReviewEntry
import com.selfcarehero.nativeapp.domain.DateTimeUtils
import com.selfcarehero.nativeapp.domain.FieldbookEngine
import com.selfcarehero.nativeapp.domain.JournalEntityLink
import com.selfcarehero.nativeapp.domain.JournalEntryType
import com.selfcarehero.nativeapp.domain.RelationshipEngine
import com.selfcarehero.nativeapp.ui.GrowthHub
import com.selfcarehero.nativeapp.ui.SanctuaryRoute
import com.selfcarehero.nativeapp.ui.SanctuaryViewModel
import com.selfcarehero.nativeapp.ui.addBecomingTurningPoint
import com.selfcarehero.nativeapp.ui.closeBecomingPathwayNotWorking
import com.selfcarehero.nativeapp.ui.compassionateResetBecomingPathway
import com.selfcarehero.nativeapp.ui.components.CairnCard
import com.selfcarehero.nativeapp.ui.components.CairnDomainTabItem
import com.selfcarehero.nativeapp.ui.components.CairnDomainTabStrip
import com.selfcarehero.nativeapp.ui.components.CairnIcons
import com.selfcarehero.nativeapp.ui.components.CairnPrimaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSecondaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSectionTitle
import com.selfcarehero.nativeapp.ui.components.CairnSelectChip
import com.selfcarehero.nativeapp.ui.components.CairnSunkenBox
import com.selfcarehero.nativeapp.ui.components.CairnTagBadge
import com.selfcarehero.nativeapp.ui.createBecomingEnvPrepTask
import com.selfcarehero.nativeapp.ui.createBecomingPathway
import com.selfcarehero.nativeapp.ui.deleteBecomingPathway
import com.selfcarehero.nativeapp.ui.deleteBecomingPractice
import com.selfcarehero.nativeapp.ui.deleteBecomingTurningPoint
import com.selfcarehero.nativeapp.ui.dismissBecomingIntro
import com.selfcarehero.nativeapp.ui.moveBecomingPractice
import com.selfcarehero.nativeapp.ui.openFieldbook
import com.selfcarehero.nativeapp.ui.pinBecomingPathwayOnToday
import com.selfcarehero.nativeapp.ui.promoteBecomingWoopToFutureHorizon
import com.selfcarehero.nativeapp.ui.recordBecomingPracticeAction
import com.selfcarehero.nativeapp.ui.resetBecomingProgressSummaryWindow
import com.selfcarehero.nativeapp.ui.restoreBecomingProgressSummaryWindow
import com.selfcarehero.nativeapp.ui.saveBecomingExtendedDetails
import com.selfcarehero.nativeapp.ui.saveBecomingRehearsalScript
import com.selfcarehero.nativeapp.ui.scheduleBecomingPracticeBlock
import com.selfcarehero.nativeapp.ui.setBecomingMeaningChooser
import com.selfcarehero.nativeapp.ui.setBecomingPathwayStatus
import com.selfcarehero.nativeapp.ui.setBecomingProgressSummaryHidden
import com.selfcarehero.nativeapp.ui.submitBecomingReview
import com.selfcarehero.nativeapp.ui.theme.CairnMonoFamily
import com.selfcarehero.nativeapp.ui.theme.LocalSanctuaryStyle
import com.selfcarehero.nativeapp.ui.toggleAllBecomingPromptsPaused
import com.selfcarehero.nativeapp.ui.toggleBecomingEntityLink
import com.selfcarehero.nativeapp.ui.toggleBecomingGentleReminder
import com.selfcarehero.nativeapp.ui.unhideBecomingOnToday
import com.selfcarehero.nativeapp.ui.updateBecomingPathway
import com.selfcarehero.nativeapp.ui.upsertBecomingPractice

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BecomingStudioSection(
    appState: AppState,
    viewModel: SanctuaryViewModel,
    onNavigate: (SanctuaryRoute) -> Unit
) {
    val style = LocalSanctuaryStyle.current
    val clipboard = LocalClipboardManager.current
    var today by remember { mutableStateOf(DateTimeUtils.todayStr()) }
    LaunchedEffect(appState.becomingLogs?.size) {
        val current = DateTimeUtils.todayStr()
        if (current != today) today = current
    }
    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000L)
            val current = DateTimeUtils.todayStr()
            if (current != today) today = current
        }
    }
    val pathways = appState.becomingPathways.orEmpty()
    val logs = appState.becomingLogs.orEmpty()
    val prefs = appState.becomingPreferences
    val externalSelectedId by viewModel.selectedBecomingPathwayId.collectAsState()

    var activeTab by rememberSaveable { mutableStateOf("direction") } // direction | practices | plan | review | sources
    var selectedPathwayId by rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(externalSelectedId) {
        if (!externalSelectedId.isNullOrBlank()) {
            selectedPathwayId = externalSelectedId
        }
    }

    var showCreatePathwayDialog by remember { mutableStateOf(false) }
    var editingPathway by remember { mutableStateOf<BecomingPathway?>(null) }
    var editingExtendedFor by remember { mutableStateOf<BecomingPathway?>(null) }
    var showDeleteConfirmFor by remember { mutableStateOf<BecomingPathway?>(null) }
    var showNotWorkingDialogFor by remember { mutableStateOf<BecomingPathway?>(null) }
    var editingPractice by remember { mutableStateOf<Pair<BecomingPathway, BecomingPractice?>?>(null) }
    var showFutureSelfSheet by remember { mutableStateOf(false) }
    var showRehearsalDialog by remember { mutableStateOf(false) }
    var showPatternPauseDialog by remember { mutableStateOf(false) }
    var showExportDialog by remember { mutableStateOf<BecomingPathway?>(null) }
    var showRevisions by rememberSaveable { mutableStateOf(false) }

    val selectedPathway = remember(pathways, selectedPathwayId) {
        pathways.firstOrNull { it.id == selectedPathwayId }
            ?: pathways.firstOrNull { it.status == "active" }
            ?: pathways.firstOrNull()
    }

    val overloadNotice = remember(pathways) {
        BecomingEngine.evaluateActivePathwayOverloadNotice(pathways)
    }

    val recentSafetyTriggered = remember(selectedPathway, logs) {
        if (selectedPathway == null) false
        else {
            val fromPathway = BecomingEngine.detectActivationOrDistress(
                selectedPathway.directionStatement,
                selectedPathway.valuesWhy,
                selectedPathway.futureSelfNote,
                selectedPathway.futureSelfSnapshot,
                selectedPathway.futureSelfLetter,
                selectedPathway.rehearsalDraft
            ).triggered
            val fromRecentLogs = logs.take(8).any { it.pathwayId == selectedPathway.id && it.safetyFlagTriggered }
            fromPathway || fromRecentLogs
        }
    }

    val relPal = style.categoryPalette("relationships")
    CairnCard(borderColor = relPal.border) {
        // Header row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            androidx.compose.foundation.layout.Box(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                CairnSectionTitle(
                    title = "Becoming Studio",
                    subtitle = "User-chosen direction translated into small, adjustable practices",
                    categoryKey = "relationships",
                    icon = CairnIcons.Sparkles
                )
            }
            CairnPrimaryButton(
                onClick = { showCreatePathwayDialog = true },
                containerColor = relPal.main,
                contentColor = style.onEmber,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Icon(CairnIcons.Plus, contentDescription = null, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(4.dp))
                Text("New Pathway", style = MaterialTheme.typography.labelSmall)
            }
        }

        // Global pause-all prompts toggle, voluntary Pause & Choose & Today visibility banner
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val allPaused = prefs?.allPromptsPaused == true
            CairnSecondaryButton(
                onClick = { viewModel.toggleAllBecomingPromptsPaused(!allPaused) },
                isActive = allPaused,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(
                    text = if (allPaused) "All Prompts Paused (Resume)" else "Pause All Prompts",
                    style = MaterialTheme.typography.labelSmall
                )
            }
            CairnSecondaryButton(
                onClick = { showPatternPauseDialog = true },
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Pause & Choose", style = MaterialTheme.typography.labelSmall)
            }
            if (prefs?.hideTodaySurface == true || prefs?.todaySnoozedDate == today) {
                CairnSecondaryButton(
                    onClick = { viewModel.unhideBecomingOnToday() },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Show Card on Today", style = MaterialTheme.typography.labelSmall)
                }
            }
        }

        if (overloadNotice != null) {
            CairnSunkenBox(borderColor = style.warn.copy(alpha = 0.55f)) {
                Text(
                    text = overloadNotice,
                    style = MaterialTheme.typography.labelSmall,
                    color = style.warn
                )
            }
        }

        // Optional plain-language intro + "What do you mean by identity shifting?" Chooser
        if (prefs?.introDismissed != true) {
            val selectedMeaningKey = prefs?.meaningChooserSelection
            CairnSunkenBox(borderColor = style.ember.copy(alpha = 0.4f)) {
                Text(
                    text = "How becoming works in Cairn",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = style.emberText
                )
                Text(
                    text = "Pick an area of life, frame what change means to you, attach small adjustable practices, and review honestly without shame or fixed day countdowns.",
                    style = MaterialTheme.typography.bodySmall,
                    color = style.text2
                )
                Text(
                    text = "What does practicing change feel like to you right now?",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    BecomingEngine.MEANING_CHOOSER_OPTIONS.forEach { opt ->
                        CairnSelectChip(
                            label = opt.label,
                            selected = selectedMeaningKey == opt.key,
                            onClick = { viewModel.setBecomingMeaningChooser(opt.key) },
                            isEmberHighlight = true
                        )
                    }
                }
                BecomingEngine.MEANING_CHOOSER_OPTIONS.firstOrNull { it.key == selectedMeaningKey }?.let { chosen ->
                    Text(
                        text = "${chosen.plainTranslation} ${chosen.starterHint}",
                        style = MaterialTheme.typography.labelSmall,
                        color = style.emberText
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    CairnSecondaryButton(
                        onClick = { viewModel.dismissBecomingIntro() },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Got it, hide intro", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }

        // Calm non-diagnostic safety notice when activation/reduced-sleep/distress phrases appear
        if (recentSafetyTriggered) {
            CairnSunkenBox(borderColor = style.warn.copy(alpha = 0.7f)) {
                Text(
                    text = "Gentle check-in & pause",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = style.warn
                )
                Text(
                    text = "A recent note mentioned sharply reduced sleep, intense racing energy, or heavy distress. Cairn is pausing goal pushes here — resting comes first. If you feel overwhelmed or unsafe, consider reaching out to someone you trust, a qualified healthcare professional, or your local emergency services.",
                    style = MaterialTheme.typography.bodySmall,
                    color = style.text
                )
            }
        }

        // Sub-navigation tabs (5 color-coded tabs with Role.Tab + 48.dp touch target)
        CairnDomainTabStrip(
            items = listOf(
                CairnDomainTabItem("direction", "Direction", "relationships", CairnIcons.Compass),
                CairnDomainTabItem("practices", "Practices", "health", CairnIcons.Flame),
                CairnDomainTabItem("plan", "Plan & Links", "deep-work", CairnIcons.Calendar),
                CairnDomainTabItem("review", "Review", "learning", CairnIcons.BookOpen),
                CairnDomainTabItem("sources", "Sources", "rest", CairnIcons.ShieldCheck)
            ),
            selectedValue = activeTab,
            onSelect = { activeTab = it }
        )

        // Pathway switcher strip
        if (pathways.isNotEmpty() && activeTab != "sources") {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                pathways.forEach { p ->
                    val statusSuffix = if (p.status != "active") " (${p.status})" else ""
                    CairnSelectChip(
                        label = "${p.domainName}$statusSuffix",
                        selected = selectedPathway?.id == p.id,
                        onClick = {
                            selectedPathwayId = p.id
                            viewModel.selectBecomingPathway(p.id)
                        },
                        categoryKey = "relationships",
                        isEmberHighlight = p.status == "active"
                    )
                }
            }
        }

        if (activeTab == "sources") {
            BecomingSourcesTabBody()
        } else if (selectedPathway == null) {
            BecomingEmptyStarterBody(
                selectedMeaningKey = prefs?.meaningChooserSelection,
                onSelectMeaning = { viewModel.setBecomingMeaningChooser(it) },
                onPickTemplate = { tpl ->
                    val practice = BecomingPractice(
                        id = BecomingEngine.generateId("bpr_tpl"),
                        title = tpl.practiceTitle,
                        minimumAction = tpl.minimumAction,
                        standardAction = tpl.standardAction,
                        stretchAction = tpl.stretchAction,
                        cueText = tpl.cueText,
                        planBAction = tpl.planBAction,
                        durationMinutes = 15
                    )
                    viewModel.createBecomingPathway(
                        domainKey = tpl.domainKey,
                        domainName = tpl.domainName,
                        icon = tpl.icon,
                        meaningFocus = prefs?.meaningChooserSelection ?: if (tpl.isRelationship) "relationships" else "habits",
                        valuesWhy = tpl.valuesWhy,
                        directionStatement = tpl.directionStatement,
                        boundaryNote = tpl.boundaryNote,
                        initialPractice = practice
                    )
                },
                onOpenCustom = { showCreatePathwayDialog = true }
            )
        } else {
            when (activeTab) {
                "direction" -> BecomingDirectionTabBody(
                    pathway = selectedPathway,
                    showRevisions = showRevisions,
                    onToggleRevisions = { showRevisions = !showRevisions },
                    onEdit = { editingPathway = selectedPathway },
                    onEditExtended = { editingExtendedFor = selectedPathway },
                    onSetStatus = { nextStatus -> viewModel.setBecomingPathwayStatus(selectedPathway.id, nextStatus) },
                    onNotWorking = { showNotWorkingDialogFor = selectedPathway },
                    onCompassionateReset = { viewModel.compassionateResetBecomingPathway(selectedPathway.id) },
                    onPinToday = { viewModel.pinBecomingPathwayOnToday(selectedPathway.id) },
                    onOpenFutureSelf = { showFutureSelfSheet = true },
                    onOpenRehearsal = { showRehearsalDialog = true },
                    onSaveRelationshipDraft = { relValues, rehearsalDraft ->
                        viewModel.saveBecomingExtendedDetails(
                            pathwayId = selectedPathway.id,
                            relationshipValues = relValues,
                            rehearsalDraft = rehearsalDraft
                        )
                    },
                    onAddCommPractice = { prompt ->
                        viewModel.upsertBecomingPractice(
                            selectedPathway.id,
                            BecomingPractice(
                                id = BecomingEngine.generateId("bpr_comm"),
                                title = prompt.title,
                                minimumAction = prompt.minimumAction,
                                standardAction = prompt.standardAction,
                                stretchAction = prompt.stretchAction,
                                cueText = prompt.cueText,
                                durationMinutes = 10
                            )
                        )
                    },
                    onExportSummary = { showExportDialog = selectedPathway },
                    onDeleteRequest = { showDeleteConfirmFor = selectedPathway }
                )

                "practices" -> BecomingPracticesTabBody(
                    pathway = selectedPathway,
                    appState = appState,
                    todayStr = today,
                    onAddPractice = { editingPractice = selectedPathway to null },
                    onEditPractice = { pr -> editingPractice = selectedPathway to pr },
                    onDeletePractice = { pr -> viewModel.deleteBecomingPractice(selectedPathway.id, pr.id) },
                    onMovePractice = { pr, delta -> viewModel.moveBecomingPractice(selectedPathway.id, pr.id, delta) },
                    onOpenRehearsal = { showRehearsalDialog = true },
                    onLogAction = { pr, outcome, size ->
                        viewModel.recordBecomingPracticeAction(
                            pathwayId = selectedPathway.id,
                            practiceId = pr.id,
                            actionType = outcome,
                            sizeUsed = size
                        )
                    },
                    onScheduleBlock = { pr -> viewModel.scheduleBecomingPracticeBlock(selectedPathway.id, pr) }
                )

                "plan" -> BecomingPlanAndLinksTabBody(
                    pathway = selectedPathway,
                    appState = appState,
                    viewModel = viewModel,
                    onEditPractice = { pr -> editingPractice = selectedPathway to pr },
                    onNavigate = onNavigate
                )

                "review" -> BecomingReviewTabBody(
                    pathway = selectedPathway,
                    appState = appState,
                    todayStr = today,
                    logs = logs.filter { it.pathwayId == selectedPathway.id },
                    onToggleSummaryHidden = { hidden -> viewModel.setBecomingProgressSummaryHidden(hidden) },
                    onResetSummaryWindow = { viewModel.resetBecomingProgressSummaryWindow() },
                    onRestoreSummaryWindow = { viewModel.restoreBecomingProgressSummaryWindow() },
                    onSubmitReview = { entryKind, outcome, ctx, diff, stillWanted, tags, easier, obstacle, learned, change, gratitude, fit ->
                        viewModel.submitBecomingReview(
                            pathwayId = selectedPathway.id,
                            practiceId = selectedPathway.practices.firstOrNull { !it.isArchived }?.id,
                            entryKind = entryKind,
                            outcome = outcome,
                            contextLabel = ctx,
                            difficultyInterpretation = diff,
                            stillWantedCheck = stillWanted,
                            frictionTags = tags,
                            whatMadeEasier = easier,
                            whatGotInTheWay = obstacle,
                            whatLearned = learned,
                            whatToChange = change,
                            gratitudeNote = gratitude,
                            fitRating = fit
                        )
                    },
                    onAddTurningPoint = { title, note, kind ->
                        viewModel.addBecomingTurningPoint(selectedPathway.id, title, note, kind)
                    },
                    onDeleteTurningPoint = { tpId ->
                        viewModel.deleteBecomingTurningPoint(selectedPathway.id, tpId)
                    },
                    onSaveExperiment = { hypo, obs ->
                        viewModel.saveBecomingExtendedDetails(
                            pathwayId = selectedPathway.id,
                            experimentHypothesis = hypo,
                            experimentObservation = obs
                        )
                    },
                    onOpenReflect = {
                        viewModel.openJournalWithLink(
                            JournalEntityLink("becoming", selectedPathway.id, "Becoming: ${selectedPathway.domainName}"),
                            JournalEntryType.DAILY_REFLECTION.id
                        )
                        onNavigate(SanctuaryRoute.REFLECT)
                    }
                )
            }
        }
    }

    // Dialog: Create or Edit Core Pathway
    if (showCreatePathwayDialog || editingPathway != null) {
        BecomingPathwayEditorDialog(
            existing = editingPathway,
            appState = appState,
            defaultFocus = prefs?.meaningChooserSelection ?: "habits",
            onDismiss = {
                showCreatePathwayDialog = false
                editingPathway = null
            },
            onSave = { domainKey, domainName, icon, focus, valuesWhy, direction, boundary, futureSelf, revNote ->
                val target = editingPathway
                if (target == null) {
                    viewModel.createBecomingPathway(
                        domainKey = domainKey,
                        domainName = domainName,
                        icon = icon,
                        meaningFocus = focus,
                        valuesWhy = valuesWhy,
                        directionStatement = direction,
                        boundaryNote = boundary,
                        futureSelfNote = futureSelf
                    )
                    showCreatePathwayDialog = false
                } else {
                    viewModel.updateBecomingPathway(
                        pathwayId = target.id,
                        domainKey = domainKey,
                        domainName = domainName,
                        icon = icon,
                        meaningFocus = focus,
                        valuesWhy = valuesWhy,
                        directionStatement = direction,
                        boundaryNote = boundary,
                        futureSelfNote = futureSelf,
                        revisionNote = revNote
                    )
                    editingPathway = null
                }
            }
        )
    }

    // Dialog: Extended Nuance, Roles, Strengths, "Not This", Outcome & Cadence
    editingExtendedFor?.let { pathway ->
        BecomingExtendedDetailsDialog(
            pathway = pathway,
            onDismiss = { editingExtendedFor = null },
            onSave = { roles, cues, strengths, examples, notThis, tensions, support, outcomeLabel, outcomeTarget, cadence ->
                viewModel.saveBecomingExtendedDetails(
                    pathwayId = pathway.id,
                    roleContexts = roles,
                    contextCues = cues,
                    strengthsNote = strengths,
                    personalExamples = examples,
                    notThisDistinction = notThis,
                    identityTensionNote = tensions,
                    socialSupportNote = support,
                    userOutcomeLabel = outcomeLabel,
                    userOutcomeTargetPerWeek = outcomeTarget,
                    reviewCadenceDays = cadence
                )
                editingExtendedFor = null
            }
        )
    }

    // Dialog: Add / Edit Observable Practice (with WOOP, COM-B, Plan B, Skill Ladder, Target)
    editingPractice?.let { (pathway, practice) ->
        BecomingPracticeEditorDialog(
            pathway = pathway,
            existing = practice,
            appState = appState,
            onDismiss = { editingPractice = null },
            onSave = { updatedPractice ->
                viewModel.upsertBecomingPractice(pathway.id, updatedPractice)
                editingPractice = null
            }
        )
    }

    // Dialog: Optional Future-Self Snapshot & Letter (with immediate Leave exit)
    if (showFutureSelfSheet && selectedPathway != null) {
        BecomingFutureSelfDialog(
            pathway = selectedPathway,
            onLeaveNow = { showFutureSelfSheet = false },
            onSave = { note, snapshot, letter, reviewDate ->
                viewModel.updateBecomingPathway(
                    pathwayId = selectedPathway.id,
                    domainKey = selectedPathway.domainKey,
                    domainName = selectedPathway.domainName,
                    icon = selectedPathway.icon,
                    meaningFocus = selectedPathway.meaningFocus,
                    valuesWhy = selectedPathway.valuesWhy,
                    directionStatement = selectedPathway.directionStatement,
                    boundaryNote = selectedPathway.boundaryNote,
                    futureSelfNote = note,
                    revisionNote = "Updated optional future-self reflection"
                )
                viewModel.saveBecomingExtendedDetails(
                    pathwayId = selectedPathway.id,
                    futureSelfSnapshot = snapshot,
                    futureSelfLetter = letter,
                    futureSelfLetterReviewDate = reviewDate
                )
                showFutureSelfSheet = false
            }
        )
    }

    // Dialog: Optional Text-Only Mental Rehearsal Flow (user-controlled, no forced breathwork)
    if (showRehearsalDialog && selectedPathway != null) {
        BecomingMentalRehearsalDialog(
            pathway = selectedPathway,
            onSaveScript = { script -> viewModel.saveBecomingRehearsalScript(selectedPathway.id, script) },
            onLeave = { showRehearsalDialog = false }
        )
    }

    // Dialog: Voluntary Pattern Pause ("Pause and choose")
    if (showPatternPauseDialog) {
        BecomingPatternPauseDialog(
            pathway = selectedPathway,
            appState = appState,
            viewModel = viewModel,
            onOpenBecoming = { showPatternPauseDialog = false },
            onOpenReflect = {
                selectedPathway?.let { pw ->
                    viewModel.openJournalWithLink(
                        JournalEntityLink("becoming", pw.id, "Becoming: ${pw.domainName}"),
                        JournalEntryType.DAILY_REFLECTION.id
                    )
                }
                showPatternPauseDialog = false
                onNavigate(SanctuaryRoute.REFLECT)
            },
            onDismiss = { showPatternPauseDialog = false }
        )
    }

    // Dialog: "This is not working" conscious archive route
    showNotWorkingDialogFor?.let { pathway ->
        var reasonDraft by remember { mutableStateOf("") }
        Dialog(onDismissRequest = { showNotWorkingDialogFor = null }) {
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
                        text = "Close pathway without shame",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        text = "Stopping something that no longer fits is honest data, not failure. Your notes stay safely archived in case you ever want them.",
                        style = MaterialTheme.typography.bodySmall,
                        color = style.text2
                    )
                    OutlinedTextField(
                        value = reasonDraft,
                        onValueChange = { reasonDraft = it },
                        label = { Text("What did not fit or why stop now? (optional)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        CairnSecondaryButton(
                            onClick = { showNotWorkingDialogFor = null },
                            modifier = Modifier.weight(1f)
                        ) { Text("Keep Open") }
                        CairnPrimaryButton(
                            onClick = {
                                viewModel.closeBecomingPathwayNotWorking(pathway.id, reasonDraft)
                                showNotWorkingDialogFor = null
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("Archive Cleanly") }
                    }
                }
            }
        }
    }

    // Dialog: Delete Confirmation
    showDeleteConfirmFor?.let { pathway ->
        Dialog(onDismissRequest = { showDeleteConfirmFor = null }) {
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
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Delete pathway?",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        text = "This removes \"${pathway.domainName}\" and its Becoming logs. Your linked goals, habits, and Reflect journal entries remain untouched.",
                        style = MaterialTheme.typography.bodySmall,
                        color = style.text2
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        CairnSecondaryButton(
                            onClick = { showDeleteConfirmFor = null },
                            modifier = Modifier.weight(1f)
                        ) { Text("Keep") }
                        CairnPrimaryButton(
                            onClick = {
                                viewModel.deleteBecomingPathway(pathway.id)
                                showDeleteConfirmFor = null
                            },
                            containerColor = style.danger,
                            modifier = Modifier.weight(1f)
                        ) { Text("Delete") }
                    }
                }
            }
        }
    }

    // Dialog: Privacy-Safe Local Markdown Export Preview
    showExportDialog?.let { pathway ->
        val markdown = remember(pathway, logs) {
            BecomingEngine.exportPathwaySummaryMarkdown(pathway, logs)
        }
        Dialog(onDismissRequest = { showExportDialog = null }) {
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
                        text = "Pathway Summary Export",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        text = "Local preview only. Private Reflect journal entries are excluded.",
                        style = MaterialTheme.typography.labelSmall,
                        color = style.text2
                    )
                    CairnSunkenBox {
                        Text(
                            text = markdown,
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = CairnMonoFamily),
                            color = style.text
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        CairnSecondaryButton(
                            onClick = { showExportDialog = null },
                            modifier = Modifier.weight(1f)
                        ) { Text("Close") }
                        CairnPrimaryButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(markdown))
                                showExportDialog = null
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("Copy Markdown") }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BecomingEmptyStarterBody(
    selectedMeaningKey: String?,
    onSelectMeaning: (String) -> Unit,
    onPickTemplate: (com.selfcarehero.nativeapp.domain.BecomingDirectionTemplate) -> Unit,
    onOpenCustom: () -> Unit
) {
    val style = LocalSanctuaryStyle.current
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        CairnSunkenBox {
            Text(
                text = "Start with your own words or a gentle example",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = style.text2
            )
            Text(
                text = "Build a custom Becoming pathway or start from an example below.",
                style = MaterialTheme.typography.bodySmall,
                color = style.text2
            )
            Text(
                text = "What does practicing change feel like to you?",
                style = MaterialTheme.typography.labelSmall,
                color = style.text
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                BecomingEngine.MEANING_CHOOSER_OPTIONS.forEach { opt ->
                    CairnSelectChip(
                        label = opt.label,
                        selected = selectedMeaningKey == opt.key,
                        onClick = { onSelectMeaning(opt.key) },
                        isEmberHighlight = true
                    )
                }
            }
            CairnPrimaryButton(onClick = onOpenCustom, modifier = Modifier.fillMaxWidth()) {
                Icon(CairnIcons.Plus, contentDescription = null, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(6.dp))
                Text("Write My Own Direction", style = MaterialTheme.typography.labelMedium)
            }
        }

        BecomingEngine.DIRECTION_TEMPLATES.forEach { tpl ->
            CairnSunkenBox(borderColor = style.line) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = CairnIcons.forEmojiOrKey(tpl.icon),
                            contentDescription = null,
                            tint = style.emberText,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = tpl.domainName,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = style.text
                        )
                    }
                    if (tpl.isRelationship) {
                        CairnTagBadge(text = "Self-Choices Only", isEmber = false)
                    }
                }
                Text(tpl.directionStatement, style = MaterialTheme.typography.bodySmall, color = style.text)
                Text("Smallest step: ${tpl.minimumAction}", style = MaterialTheme.typography.labelSmall, color = style.text2)
                CairnSecondaryButton(
                    onClick = { onPickTemplate(tpl) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Use & Customize This Template", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BecomingDirectionTabBody(
    pathway: BecomingPathway,
    showRevisions: Boolean,
    onToggleRevisions: () -> Unit,
    onEdit: () -> Unit,
    onEditExtended: () -> Unit,
    onSetStatus: (String) -> Unit,
    onNotWorking: () -> Unit,
    onCompassionateReset: () -> Unit,
    onPinToday: () -> Unit,
    onOpenFutureSelf: () -> Unit,
    onOpenRehearsal: () -> Unit,
    onSaveRelationshipDraft: (List<String>, String) -> Unit,
    onAddCommPractice: (com.selfcarehero.nativeapp.domain.BecomingCommunicationPrompt) -> Unit,
    onExportSummary: () -> Unit,
    onDeleteRequest: () -> Unit
) {
    val style = LocalSanctuaryStyle.current
    val focusLabel = BecomingEngine.MEANING_FOCUSES.firstOrNull { it.first == pathway.meaningFocus }?.second
        ?: "Daily repeatable practice"
    var relValuesState by remember(pathway.id, pathway.relationshipValues) {
        mutableStateOf(pathway.relationshipValues.toSet())
    }
    var rehearsalDraftState by remember(pathway.id, pathway.rehearsalDraft) {
        mutableStateOf(pathway.rehearsalDraft)
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        CairnSunkenBox(borderColor = style.lineStrong) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = CairnIcons.forEmojiOrKey(pathway.icon),
                        contentDescription = null,
                        tint = style.emberText,
                        modifier = Modifier.size(18.dp)
                    )
                    Column {
                        Text(
                            text = pathway.domainName,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = style.text
                        )
                        Text(
                            text = "Focus: $focusLabel · Review every ${pathway.reviewCadenceDays}d",
                            style = MaterialTheme.typography.labelSmall,
                            color = style.text2
                        )
                    }
                }
                CairnTagBadge(
                    text = pathway.status.replaceFirstChar { it.uppercase() },
                    isEmber = pathway.status == "active"
                )
            }

            Text(
                text = pathway.directionStatement,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = style.text
            )

            if (pathway.valuesWhy.isNotBlank()) {
                Text("Why it matters: ${pathway.valuesWhy}", style = MaterialTheme.typography.bodySmall, color = style.text2)
            }
            if (pathway.boundaryNote.isNotBlank()) {
                Text("Will not sacrifice: ${pathway.boundaryNote}", style = MaterialTheme.typography.labelSmall, color = style.emberText)
            }
            if (pathway.roleContexts.isNotEmpty()) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    pathway.roleContexts.forEach { rc -> CairnTagBadge(text = rc, isEmber = false) }
                }
            }
            if (pathway.strengthsNote.isNotBlank()) {
                Text("Strengths I already bring: ${pathway.strengthsNote}", style = MaterialTheme.typography.labelSmall, color = style.text2)
            }
            if (pathway.personalExamples.isNotBlank()) {
                Text("Real moments that showed this: ${pathway.personalExamples}", style = MaterialTheme.typography.labelSmall, color = style.text2)
            }
            if (pathway.notThisDistinction.isNotBlank()) {
                Text("What this is NOT: ${pathway.notThisDistinction}", style = MaterialTheme.typography.labelSmall, color = style.text2)
            }
            if (pathway.identityTensionNote.isNotBlank()) {
                Text("Balancing tension: ${pathway.identityTensionNote}", style = MaterialTheme.typography.labelSmall, color = style.text2)
            }
            if (pathway.socialSupportNote.isNotBlank()) {
                Text("Support & accountability: ${pathway.socialSupportNote}", style = MaterialTheme.typography.labelSmall, color = style.text2)
            }
            if (pathway.userOutcomeLabel.isNotBlank()) {
                Text(
                    text = "My own milestone: ${pathway.userOutcomeLabel} (${pathway.userOutcomeTargetPerWeek}/wk)",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                    color = style.emberText
                )
            }
            if (pathway.futureSelfNote.isNotBlank() || pathway.futureSelfSnapshot.isNotBlank()) {
                Text(
                    text = "Optional future-self note: ${pathway.futureSelfSnapshot.ifBlank { pathway.futureSelfNote }}",
                    style = MaterialTheme.typography.labelSmall,
                    color = style.text2
                )
            }
            if (pathway.stopReasonNote.isNotBlank() && pathway.status == "archived") {
                Text(
                    text = "Archive note: ${pathway.stopReasonNote}",
                    style = MaterialTheme.typography.labelSmall,
                    color = style.text2
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CairnPrimaryButton(onClick = onEdit, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)) {
                    Text("Edit Direction", style = MaterialTheme.typography.labelSmall)
                }
                CairnSecondaryButton(onClick = onEditExtended, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)) {
                    Text("Roles, Strengths & Outcomes", style = MaterialTheme.typography.labelSmall)
                }
                if (pathway.status == "active") {
                    CairnSecondaryButton(onClick = onPinToday, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)) {
                        Text(if (pathway.pinnedOnToday) "Featured on Today" else "Feature on Today", style = MaterialTheme.typography.labelSmall)
                    }
                    CairnSecondaryButton(onClick = { onSetStatus("paused") }, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)) {
                        Text("Pause", style = MaterialTheme.typography.labelSmall)
                    }
                } else {
                    CairnSecondaryButton(onClick = { onSetStatus("active") }, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)) {
                        Text("Resume", style = MaterialTheme.typography.labelSmall)
                    }
                }
                CairnSecondaryButton(onClick = onCompassionateReset, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)) {
                    Text("Fresh Start", style = MaterialTheme.typography.labelSmall)
                }
                if (pathway.status != "archived") {
                    CairnSecondaryButton(onClick = onNotWorking, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)) {
                        Text("Not Working", style = MaterialTheme.typography.labelSmall)
                    }
                }
                CairnSecondaryButton(onClick = onOpenRehearsal, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp), modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("Mental Rehearsal", style = MaterialTheme.typography.labelSmall)
                }
                CairnSecondaryButton(onClick = onOpenFutureSelf, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)) {
                    Text("Future-Self / Letter", style = MaterialTheme.typography.labelSmall)
                }
                CairnSecondaryButton(onClick = onExportSummary, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)) {
                    Text("Export", style = MaterialTheme.typography.labelSmall)
                }
                CairnSecondaryButton(onClick = onDeleteRequest, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)) {
                    Text("Delete", style = MaterialTheme.typography.labelSmall, color = style.danger)
                }
            }

            if (pathway.revisions.isNotEmpty()) {
                HorizontalDivider(color = style.line)
                CairnSecondaryButton(onClick = onToggleRevisions, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = if (showRevisions) "Hide Revision History (${pathway.revisions.size})" else "Show Revision History (${pathway.revisions.size})",
                        style = MaterialTheme.typography.labelSmall
                    )
                }
                if (showRevisions) {
                    pathway.revisions.take(5).forEach { rev ->
                        Text(
                            text = "• ${rev.note}: \"${rev.directionStatement}\"",
                            style = MaterialTheme.typography.labelSmall,
                            color = style.text2
                        )
                    }
                }
            }
        }

        // Relationship Specialization Card (#72-#80)
        if (pathway.isRelationshipDomain) {
            CairnSunkenBox(borderColor = style.ember.copy(alpha = 0.45f)) {
                Text(
                    text = "Relationship communication & boundaries",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = style.emberText
                )
                Text(
                    text = "Focused strictly on your listening, clarity, repair, and boundaries — never on steering someone else's emotions. Education & skill-building is distinct from couples therapy or crisis support.",
                    style = MaterialTheme.typography.labelSmall,
                    color = style.text2
                )
                Text("Personal relationship values", style = MaterialTheme.typography.labelSmall, color = style.text)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    BecomingEngine.RELATIONSHIP_VALUES.forEach { rv ->
                        CairnSelectChip(
                            label = rv,
                            selected = rv in relValuesState,
                            onClick = {
                                val next = if (rv in relValuesState) relValuesState - rv else relValuesState + rv
                                relValuesState = next
                                onSaveRelationshipDraft(next.toList(), rehearsalDraftState)
                            },
                            isEmberHighlight = true
                        )
                    }
                }
                OutlinedTextField(
                    value = rehearsalDraftState,
                    onValueChange = { rehearsalDraftState = it },
                    label = { Text("Private conversation / boundary rehearsal (using 'I' statements)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                if (BecomingEngine.detectRelationshipControlLanguage(rehearsalDraftState)) {
                    Text(
                        text = "Tip: reframe toward what you want to share or uphold cleanly, rather than making the other person agree or react a certain way.",
                        style = MaterialTheme.typography.labelSmall,
                        color = style.warn
                    )
                }
                CairnSecondaryButton(
                    onClick = { onSaveRelationshipDraft(relValuesState.toList(), rehearsalDraftState) },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text("Save Rehearsal Draft", style = MaterialTheme.typography.labelSmall)
                }

                HorizontalDivider(color = style.line)
                Text("Communication practice menu", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = style.text)
                BecomingEngine.COMMUNICATION_PRACTICE_MENU.forEach { prompt ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(prompt.title, style = MaterialTheme.typography.labelMedium, color = style.text)
                            Text("Min: ${prompt.minimumAction}", style = MaterialTheme.typography.labelSmall, color = style.text2)
                        }
                        CairnSecondaryButton(
                            onClick = { onAddCommPractice(prompt) },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text("+ Practice", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BecomingPracticesTabBody(
    pathway: BecomingPathway,
    appState: AppState,
    todayStr: String,
    onAddPractice: () -> Unit,
    onEditPractice: (BecomingPractice) -> Unit,
    onDeletePractice: (BecomingPractice) -> Unit,
    onMovePractice: (BecomingPractice, Int) -> Unit,
    onOpenRehearsal: () -> Unit,
    onLogAction: (BecomingPractice, String, String) -> Unit,
    onScheduleBlock: (BecomingPractice) -> Unit
) {
    val style = LocalSanctuaryStyle.current
    val lowEnergy = appState.lowEnergyMode || appState.mvdModeEnabled == true
    val activePractices = pathway.practices.filter { !it.isArchived }
    val todayLogs = appState.becomingLogs.orEmpty().filter { it.pathwayId == pathway.id && it.dateStr == todayStr }
    val repeatStats = remember(pathway, appState.becomingLogs, todayStr) {
        BecomingEngine.computeRepeatAndRecoveryStats(pathway, appState.becomingLogs.orEmpty(), todayStr)
    }
    val nodeMap = remember(appState.nodes) { appState.nodes.associateBy { it.id } }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Weekly flexibility & recovery counter (#30)
        CairnSunkenBox(borderColor = style.line) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${repeatStats.totalThisWeek}/${repeatStats.weeklyTarget} times this 7d window",
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = CairnMonoFamily),
                        color = style.emberText
                    )
                    Text(
                        text = if (repeatStats.returnsAfterMissCount > 0) {
                            "${repeatStats.returnsAfterMissCount} calm return(s) after a break — skipping never erases progress."
                        } else {
                            "Flexible rhythm — misses carry zero penalty."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = style.text2
                    )
                }
                CairnPrimaryButton(
                    onClick = onAddPractice,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(CairnIcons.Plus, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add Practice", style = MaterialTheme.typography.labelSmall)
                }
            }
        }

        if (lowEnergy) {
            Text(
                text = "Low-Energy Mode: Minimum fallback versions are highlighted.",
                style = MaterialTheme.typography.labelSmall,
                color = style.emberText
            )
        }

        if (activePractices.isEmpty()) {
            CairnSunkenBox {
                Text(
                    text = "Translate \"${pathway.directionStatement}\" into 1 small observable practice with a smallest fallback version.",
                    style = MaterialTheme.typography.bodySmall,
                    color = style.text2
                )
            }
        } else {
            activePractices.forEachIndexed { idx, pr ->
                val latestEntry = todayLogs.lastOrNull { it.practiceId == pr.id }
                val latestToday = latestEntry?.outcome
                val linkedSkill = pr.linkedSkillId?.let { nodeMap[it] }
                CairnSunkenBox(borderColor = if (latestToday == "done" || latestToday == "adapted") style.ok.copy(alpha = 0.5f) else style.line) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                text = pr.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = style.text
                            )
                            Text(
                                text = "${pr.weeklyTargetCount}x/wk · ~${pr.durationMinutes}m",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                                color = style.text2
                            )
                        }
                        if (latestToday != null) {
                            CairnTagBadge(
                                text = when {
                                    latestToday == "done" -> "Practised today"
                                    latestEntry?.sizeUsed == "adjusted" || latestEntry?.sizeUsed == "plan_b" -> "Adjusted today"
                                    latestToday == "adapted" -> "Smaller version today"
                                    else -> "Not today"
                                },
                                isEmber = latestToday != "not_today"
                            )
                        }
                    }

                    if (linkedSkill != null || !pr.linkedResourceTitle.isNullOrBlank()) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            linkedSkill?.let { sk ->
                                CairnTagBadge(text = "Skill Ladder: ${sk.n}", isEmber = true)
                            }
                            pr.linkedResourceTitle?.let { res ->
                                CairnTagBadge(text = "From: $res", isEmber = false)
                            }
                        }
                    }

                    if (pr.minimumAction.isNotBlank()) {
                        Text(
                            text = "Minimum: ${pr.minimumAction}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = if (lowEnergy) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (lowEnergy) style.emberText else style.text2
                        )
                    }
                    if (pr.standardAction.isNotBlank()) {
                        Text("Standard: ${pr.standardAction}", style = MaterialTheme.typography.bodySmall, color = style.text)
                    }
                    if (pr.goodEnoughDefinition.isNotBlank()) {
                        Text("Good enough: ${pr.goodEnoughDefinition}", style = MaterialTheme.typography.labelSmall, color = style.ok)
                    }
                    if (pr.stretchAction.isNotBlank()) {
                        Text("Stretch (optional): ${pr.stretchAction}", style = MaterialTheme.typography.labelSmall, color = style.text2)
                    }
                    if (pr.planBAction.isNotBlank()) {
                        Text("Plan B (disrupted day): ${pr.planBAction}", style = MaterialTheme.typography.labelSmall, color = style.emberText)
                    }
                    if (pr.cueText.isNotBlank()) {
                        Text("Cue: ${pr.cueText}", style = MaterialTheme.typography.labelSmall, color = style.emberText)
                    }
                    if (pr.woopObstacle.isNotBlank() || pr.woopPlan.isNotBlank()) {
                        Text(
                            text = "If \"${pr.woopObstacle.ifBlank { "friction hits" }}\" -> \"${pr.woopPlan.ifBlank { "use Minimum" }}\"",
                            style = MaterialTheme.typography.labelSmall,
                            color = style.text2
                        )
                    }

                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        CairnPrimaryButton(
                            onClick = { onLogAction(pr, "done", if (lowEnergy) "minimum" else "standard") },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) { Text("Practised", style = MaterialTheme.typography.labelSmall) }
                        CairnSecondaryButton(
                            onClick = { onLogAction(pr, "adapted", "minimum") },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) { Text("Tried a smaller version", style = MaterialTheme.typography.labelSmall) }
                        CairnSecondaryButton(
                            onClick = { onLogAction(pr, "adjusted", if (pr.planBAction.isNotBlank()) "plan_b" else "adjusted") },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) { Text("Adjusted it", style = MaterialTheme.typography.labelSmall) }
                        CairnSecondaryButton(
                            onClick = { onLogAction(pr, "not_today", "minimum") },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) { Text("Not today", style = MaterialTheme.typography.labelSmall) }
                        CairnSecondaryButton(
                            onClick = onOpenRehearsal,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) { Text("Rehearse", style = MaterialTheme.typography.labelSmall) }
                        CairnSecondaryButton(
                            onClick = { onScheduleBlock(pr) },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) { Text("Schedule Block", style = MaterialTheme.typography.labelSmall) }
                        if (activePractices.size > 1) {
                            if (idx > 0) {
                                CairnSecondaryButton(
                                    onClick = { onMovePractice(pr, -1) },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) { Text("Move Up", style = MaterialTheme.typography.labelSmall) }
                            }
                            if (idx < activePractices.lastIndex) {
                                CairnSecondaryButton(
                                    onClick = { onMovePractice(pr, 1) },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) { Text("Move Down", style = MaterialTheme.typography.labelSmall) }
                            }
                        }
                        CairnSecondaryButton(
                            onClick = { onEditPractice(pr) },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) { Text("Edit", style = MaterialTheme.typography.labelSmall) }
                        CairnSecondaryButton(
                            onClick = { onDeletePractice(pr) },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) { Text("Remove", style = MaterialTheme.typography.labelSmall, color = style.danger) }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BecomingPlanAndLinksTabBody(
    pathway: BecomingPathway,
    appState: AppState,
    viewModel: SanctuaryViewModel,
    onEditPractice: (BecomingPractice) -> Unit,
    onNavigate: (SanctuaryRoute) -> Unit
) {
    val style = LocalSanctuaryStyle.current
    val resolvedLinks = remember(pathway, appState) {
        BecomingEngine.resolveLinkedEntities(pathway, appState)
    }
    val capacity = remember(appState) {
        BecomingEngine.evaluateTodayCapacity(appState)
    }
    val obstacleLibrary = remember(appState.becomingPathways, appState.becomingLogs, appState.becomingPreferences) {
        BecomingEngine.collectObstacleLibrary(
            appState.becomingPathways.orEmpty(),
            appState.becomingLogs.orEmpty(),
            appState.becomingPreferences
        )
    }
    var selectedBarrier by rememberSaveable(pathway.id) {
        mutableStateOf(pathway.practices.firstOrNull { !it.isArchived }?.comBBarrier ?: "none")
    }
    val barrierAdvice = remember(selectedBarrier, pathway.isRelationshipDomain) {
        BecomingEngine.computeBarrierAdjustment(selectedBarrier, pathway.isRelationshipDomain)
    }
    val reminderId = "rm_bec_${pathway.id}"
    val existingReminder = appState.rm.firstOrNull { it.id == reminderId && it.active != false }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // 0. Live Today Capacity Check (#38)
        CairnSunkenBox(borderColor = if (capacity.overloadWarning != null) style.warn.copy(alpha = 0.6f) else style.line) {
            Text(
                text = "Today realistic capacity check",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = if (capacity.overloadWarning != null) style.warn else style.text2
            )
            Text(
                text = capacity.capacitySummary,
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                color = style.text
            )
            capacity.overloadWarning?.let { warn ->
                Text(text = warn, style = MaterialTheme.typography.labelSmall, color = style.warn)
            }
        }

        // 1. COM-B Barrier Check + Obstacle Library + Environment Prep Task
        CairnSunkenBox {
            Text(
                text = "If it felt hard — adjust action or environment",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = style.text2
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                BecomingEngine.COM_B_OPTIONS.forEach { (key, label) ->
                    CairnSelectChip(
                        label = label,
                        selected = selectedBarrier == key,
                        onClick = { selectedBarrier = key },
                        isEmberHighlight = true
                    )
                }
            }
            Text(
                text = "${barrierAdvice.adjustmentArea}: ${barrierAdvice.headline}",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = style.emberText
            )
            barrierAdvice.concreteOptions.forEach { opt ->
                Text("• $opt", style = MaterialTheme.typography.labelSmall, color = style.text2)
            }
            barrierAdvice.envPrepTaskTitle?.let { prepTitle ->
                CairnSecondaryButton(
                    onClick = { viewModel.createBecomingEnvPrepTask(pathway.id, prepTitle) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("+ Add Setup Prep Task: \"$prepTitle\"", style = MaterialTheme.typography.labelSmall)
                }
            }
            if (obstacleLibrary.isNotEmpty()) {
                Text("Your recurring obstacles:", style = MaterialTheme.typography.labelSmall, color = style.text2)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    obstacleLibrary.take(8).forEach { obs -> CairnTagBadge(text = obs, isEmber = false) }
                }
            }
            pathway.practices.firstOrNull { !it.isArchived }?.let { firstPr ->
                CairnSecondaryButton(
                    onClick = { onEditPractice(firstPr) },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Edit WOOP / Obstacle / Size on '${firstPr.title}'", style = MaterialTheme.typography.labelSmall) }
            }
        }

        // 2. Schedule, Future Horizon & Gentle Reminder
        CairnSunkenBox {
            Text(
                text = "Schedule, horizon & gentle reminder",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = style.text2
            )
            Text(
                text = "Reminders stay gentle normal alerts unless you configure an alarm separately. Nothing here copies private journal entries.",
                style = MaterialTheme.typography.labelSmall,
                color = style.text2
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                pathway.practices.firstOrNull { !it.isArchived }?.let { firstPr ->
                    CairnPrimaryButton(
                        onClick = { viewModel.scheduleBecomingPracticeBlock(pathway.id, firstPr) },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Icon(CairnIcons.Calendar, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Find Open Block Today", style = MaterialTheme.typography.labelSmall)
                    }
                    CairnSecondaryButton(
                        onClick = { viewModel.promoteBecomingWoopToFutureHorizon(pathway.id, firstPr) },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Text("Promote WOOP → Horizon", style = MaterialTheme.typography.labelSmall)
                    }
                }
                CairnSecondaryButton(
                    onClick = {
                        viewModel.toggleBecomingGentleReminder(
                            pathwayId = pathway.id,
                            timeHHMM = existingReminder?.tm ?: "09:00",
                            enabled = existingReminder == null
                        )
                    },
                    isActive = existingReminder != null,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Icon(CairnIcons.Bell, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = if (existingReminder != null) "Gentle Reminder On (${existingReminder.tm})" else "Add Gentle Reminder (09:00)",
                        style = MaterialTheme.typography.labelSmall
                    )
                }
                CairnSecondaryButton(
                    onClick = {
                        viewModel.openJournalWithLink(
                            JournalEntityLink("becoming", pathway.id, "Becoming: ${pathway.domainName}"),
                            JournalEntryType.DAILY_REFLECTION.id
                        )
                        onNavigate(SanctuaryRoute.REFLECT)
                    },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text("Reflect Privately", style = MaterialTheme.typography.labelSmall)
                }
            }
        }

        // 3. Connected Existing Cairn Items (by real IDs, incl. Learning Library)
        CairnSunkenBox {
            Text(
                text = "CONNECTED CAIRN ITEMS (${resolvedLinks.activeCount})",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = style.text2
            )
            if (resolvedLinks.staleCount > 0) {
                Text(
                    text = "${resolvedLinks.staleCount} previously linked item(s) were removed elsewhere and are safely ignored.",
                    style = MaterialTheme.typography.labelSmall,
                    color = style.warn
                )
            }
            if (resolvedLinks.items.isNotEmpty()) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    resolvedLinks.items.forEach { item ->
                        CairnTagBadge(text = "${item.linkType}: ${item.label}", isEmber = item.exists)
                    }
                }
            }
            val fbEvidence = remember(appState.fieldbookGuides, appState.fieldbookUseLogs, pathway.id) {
                FieldbookEngine.summarizeEvidenceForPathway(appState, pathway.id)
            }
            val fbGuides = remember(appState.fieldbookGuides, pathway.id) {
                FieldbookEngine.findGuidesForPathway(appState, pathway.id)
            }
            if (fbGuides.isNotEmpty() || fbEvidence.totalUses > 0) {
                HorizontalDivider(color = style.line)
                Text(
                    text = "Fieldbook practice evidence",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = style.emberText
                )
                Text(
                    text = fbEvidence.headline,
                    style = MaterialTheme.typography.bodySmall,
                    color = style.text
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    fbGuides.forEach { guide ->
                        CairnSecondaryButton(
                            onClick = { viewModel.openFieldbook(guide.id) },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(CairnIcons.BookOpen, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("${guide.title} (${guide.useCount}×)", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }

            val goals = appState.connectedGoals.orEmpty().take(4)
            if (goals.isNotEmpty()) {
                Text("Link Goals", style = MaterialTheme.typography.labelSmall, color = style.text2)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    goals.forEach { g ->
                        CairnSelectChip(
                            label = g.title,
                            selected = g.id in pathway.linkedGoalIds,
                            onClick = { viewModel.toggleBecomingEntityLink(pathway.id, "goal", g.id) },
                            isEmberHighlight = true
                        )
                    }
                }
            }

            val habits = appState.nodes.filter { it.p != "0" }.take(5)
            if (habits.isNotEmpty()) {
                Text("Link Habits & Skills", style = MaterialTheme.typography.labelSmall, color = style.text2)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    habits.forEach { n ->
                        CairnSelectChip(
                            label = n.n,
                            selected = n.id in pathway.linkedHabitIds,
                            onClick = { viewModel.toggleBecomingEntityLink(pathway.id, "habit", n.id) },
                            isEmberHighlight = true
                        )
                    }
                }
            }

            val tasks = appState.connectedTasks.orEmpty().filter {
                it.status != "done" && it.status != "completed" && it.completedAt == null
            }.take(4)
            if (tasks.isNotEmpty()) {
                Text("Link Open Tasks", style = MaterialTheme.typography.labelSmall, color = style.text2)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    tasks.forEach { t ->
                        CairnSelectChip(
                            label = t.title,
                            selected = t.id in pathway.linkedTaskIds,
                            onClick = { viewModel.toggleBecomingEntityLink(pathway.id, "task", t.id) },
                            isEmberHighlight = true
                        )
                    }
                }
            }

            val roadmaps = appState.roadmapGoals.take(4)
            if (roadmaps.isNotEmpty()) {
                Text("Link Roadmaps", style = MaterialTheme.typography.labelSmall, color = style.text2)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    roadmaps.forEach { rm ->
                        CairnSelectChip(
                            label = rm.title,
                            selected = rm.id in pathway.linkedRoadmapGoalIds,
                            onClick = { viewModel.toggleBecomingEntityLink(pathway.id, "roadmap", rm.id) },
                            isEmberHighlight = true
                        )
                    }
                }
            }

            val learned = appState.learnedItems.orEmpty().take(4)
            if (learned.isNotEmpty()) {
                Text("Link Recall & Things Learned", style = MaterialTheme.typography.labelSmall, color = style.text2)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    learned.forEach { li ->
                        CairnSelectChip(
                            label = li.title,
                            selected = li.id in pathway.linkedLearnedIds,
                            onClick = { viewModel.toggleBecomingEntityLink(pathway.id, "learned", li.id) },
                            isEmberHighlight = true
                        )
                    }
                }
            }

            val courses = appState.courses.orEmpty().take(4)
            if (courses.isNotEmpty()) {
                Text("Link Courses", style = MaterialTheme.typography.labelSmall, color = style.text2)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    courses.forEach { c ->
                        CairnSelectChip(
                            label = c.title,
                            selected = c.id in pathway.linkedCourseIds,
                            onClick = { viewModel.toggleBecomingEntityLink(pathway.id, "course", c.id) },
                            isEmberHighlight = true
                        )
                    }
                }
            }

            val books = appState.bookResources.take(4)
            if (books.isNotEmpty()) {
                Text("Link Books", style = MaterialTheme.typography.labelSmall, color = style.text2)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    books.forEach { b ->
                        CairnSelectChip(
                            label = b.title,
                            selected = b.id in pathway.linkedBookIds,
                            onClick = { viewModel.toggleBecomingEntityLink(pathway.id, "book", b.id) },
                            isEmberHighlight = true
                        )
                    }
                }
            }

            val videos = appState.videoResources.take(4)
            if (videos.isNotEmpty()) {
                Text("Link Videos", style = MaterialTheme.typography.labelSmall, color = style.text2)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    videos.forEach { v ->
                        CairnSelectChip(
                            label = v.title,
                            selected = v.id in pathway.linkedVideoIds,
                            onClick = { viewModel.toggleBecomingEntityLink(pathway.id, "video", v.id) },
                            isEmberHighlight = true
                        )
                    }
                }
            }

            if (goals.isEmpty() && habits.isEmpty() && tasks.isEmpty() && roadmaps.isEmpty() && courses.isEmpty()) {
                CairnSecondaryButton(onClick = { viewModel.selectGrowthHub(GrowthHub.DOMAINS) }) {
                    Text("Create Habits or Roadmaps in Growth to Link Here", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BecomingReviewTabBody(
    pathway: BecomingPathway,
    appState: AppState,
    todayStr: String,
    logs: List<BecomingReviewEntry>,
    onToggleSummaryHidden: (Boolean) -> Unit,
    onResetSummaryWindow: () -> Unit,
    onRestoreSummaryWindow: () -> Unit,
    onSubmitReview: (
        entryKind: String,
        outcome: String,
        contextLabel: String,
        difficultyInterpretation: String,
        stillWantedCheck: String,
        tags: List<String>,
        whatMadeEasier: String,
        whatGotInTheWay: String,
        whatLearned: String,
        whatToChange: String,
        gratitudeNote: String,
        fitRating: String
    ) -> Unit,
    onAddTurningPoint: (String, String, String) -> Unit,
    onDeleteTurningPoint: (String) -> Unit,
    onSaveExperiment: (String, String) -> Unit,
    onOpenReflect: () -> Unit
) {
    val style = LocalSanctuaryStyle.current
    var subMode by rememberSaveable(pathway.id) { mutableStateOf("checkin") } // checkin | turning_points | experiment
    var summaryWindowDays by rememberSaveable { mutableIntStateOf(28) } // 7 or 28 (4 weeks, non-clinical)
    val prefs = appState.becomingPreferences
    val summaryHidden = prefs?.hideProgressSummaries == true
    val resetAtMs = prefs?.progressSummaryResetAtMs
    val summary = remember(appState, summaryWindowDays, todayStr, resetAtMs) {
        BecomingEngine.computeInsightsSummary(
            state = appState,
            windowDays = summaryWindowDays,
            todayStr = todayStr,
            sinceMs = resetAtMs
        )
    }
    var contextLabel by rememberSaveable(pathway.id) { mutableStateOf(pathway.roleContexts.firstOrNull().orEmpty()) }
    var diffMeaning by rememberSaveable(pathway.id) { mutableStateOf("") }
    var stillWanted by rememberSaveable(pathway.id) { mutableStateOf("") }
    var whatMadeEasier by rememberSaveable(pathway.id) { mutableStateOf("") }
    var whatGotInTheWay by rememberSaveable(pathway.id) { mutableStateOf("") }
    var whatLearned by rememberSaveable(pathway.id) { mutableStateOf("") }
    var whatToChange by rememberSaveable(pathway.id) { mutableStateOf("") }
    var gratitudeNote by rememberSaveable(pathway.id) { mutableStateOf("") }
    var fitRating by rememberSaveable(pathway.id) { mutableStateOf("unsure") }
    var selectedTags by remember { mutableStateOf<Set<String>>(emptySet()) }

    var tpTitle by rememberSaveable(pathway.id) { mutableStateOf("") }
    var tpNote by rememberSaveable(pathway.id) { mutableStateOf("") }
    var tpKind by rememberSaveable(pathway.id) { mutableStateOf("learning") }

    var expHypo by remember(pathway.id, pathway.experimentHypothesis) { mutableStateOf(pathway.experimentHypothesis) }
    var expObs by remember(pathway.id, pathway.experimentObservation) { mutableStateOf(pathway.experimentObservation) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Optional Progress Summary: Observed activity clearly separated from self-reports
        CairnSunkenBox(borderColor = style.lineStrong) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Optional progress summary",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = style.emberText,
                    modifier = Modifier.weight(1f)
                )
                CairnSecondaryButton(
                    onClick = { onToggleSummaryHidden(!summaryHidden) },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(if (summaryHidden) "Show" else "Hide", style = MaterialTheme.typography.labelSmall)
                }
            }
            if (!summaryHidden) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    CairnSelectChip(
                        label = "Last 7 days",
                        selected = summaryWindowDays == 7,
                        onClick = { summaryWindowDays = 7 },
                        isEmberHighlight = true
                    )
                    CairnSelectChip(
                        label = "4-week view (28d)",
                        selected = summaryWindowDays == 28,
                        onClick = { summaryWindowDays = 28 },
                        isEmberHighlight = true
                    )
                    CairnSecondaryButton(
                        onClick = onResetSummaryWindow,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) { Text("Reset summary view", style = MaterialTheme.typography.labelSmall) }
                    if (resetAtMs != null) {
                        CairnSecondaryButton(
                            onClick = onRestoreSummaryWindow,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) { Text("Show full history", style = MaterialTheme.typography.labelSmall) }
                    }
                }
                Text(
                    text = "Observed activity (no clinical claims): ${summary.completionsInWindow} practised · ${summary.adaptationsInWindow} smaller/adjusted · ${summary.notTodayInWindow} not today · ${summary.returnsAfterMissInWindow} calm return(s) after a break · ${summary.completedBlocksInWindow}/${summary.scheduledBlocksInWindow} linked blocks done.",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                    color = style.text
                )
                Text(
                    text = "Self-reports & reflections: ${summary.fitUsefulCount} helpful · ${summary.fitNeutralCount} neutral · ${summary.fitUnhelpfulCount} heavy · ${summary.fitUnsureCount} unsure · ${pathway.turningPoints.size} turning point(s).",
                    style = MaterialTheme.typography.labelSmall,
                    color = style.text2
                )
                Text(
                    text = "Resetting only starts this summary fresh — your past logs and private journals stay untouched.",
                    style = MaterialTheme.typography.labelSmall,
                    color = style.text3
                )
            } else {
                Text(
                    text = "Summary hidden at your request. Logging still works whenever you want it.",
                    style = MaterialTheme.typography.labelSmall,
                    color = style.text2
                )
            }
        }

        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(
                "checkin" to "Check-In Review",
                "turning_points" to "Turning Points (${pathway.turningPoints.size})",
                "experiment" to "Personal Experiment"
            ).forEach { (key, label) ->
                CairnSelectChip(
                    label = label,
                    selected = subMode == key,
                    onClick = { subMode = key },
                    isEmberHighlight = true
                )
            }
        }

        when (subMode) {
            "checkin" -> {
                CairnSunkenBox {
                    Text(
                        text = "Non-shaming check-in review",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text2
                    )
                    Text(
                        text = "Every field is optional. Use 'I don't know yet' or skip cleanly anytime.",
                        style = MaterialTheme.typography.labelSmall,
                        color = style.text2
                    )

                    Text("Context where this happened", style = MaterialTheme.typography.labelSmall, color = style.text2)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        BecomingEngine.ROLE_CONTEXT_OPTIONS.forEach { rc ->
                            CairnSelectChip(
                                label = rc,
                                selected = contextLabel == rc,
                                onClick = { contextLabel = if (contextLabel == rc) "" else rc }
                            )
                        }
                    }

                    Text("When it felt hard, what did difficulty signal?", style = MaterialTheme.typography.labelSmall, color = style.text2)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        BecomingEngine.DIFFICULTY_MEANING_OPTIONS.forEach { (k, label) ->
                            CairnSelectChip(
                                label = label,
                                selected = diffMeaning == k,
                                onClick = { diffMeaning = if (diffMeaning == k) "" else k }
                            )
                        }
                    }

                    Text("Do you still want this direction?", style = MaterialTheme.typography.labelSmall, color = style.text2)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        BecomingEngine.UNCERTAINTY_CHECK_OPTIONS.forEach { (k, label) ->
                            CairnSelectChip(
                                label = label,
                                selected = stillWanted == k,
                                onClick = { stillWanted = if (stillWanted == k) "" else k },
                                isEmberHighlight = true
                            )
                        }
                    }

                    OutlinedTextField(
                        value = whatMadeEasier,
                        onValueChange = { whatMadeEasier = it },
                        label = { Text("What helped or made this easier? (optional)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = whatGotInTheWay,
                        onValueChange = { whatGotInTheWay = it },
                        label = { Text("What got in the way? (optional)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = whatLearned,
                        onValueChange = { whatLearned = it },
                        label = { Text("What did you notice or learn? (optional)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = whatToChange,
                        onValueChange = { whatToChange = it },
                        label = { Text("One tiny adjustment next week (optional)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = gratitudeNote,
                        onValueChange = { gratitudeNote = it },
                        label = { Text("Small good moment or savoring note (optional)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (pathway.isRelationshipDomain) {
                        CairnSunkenBox(borderColor = style.lineStrong) {
                            Text(
                                text = "Reciprocity & repair check (your actions only)",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = style.emberText
                            )
                            Text(
                                text = "• Reciprocity: Does this connection feel mutual and respectful over time — without scoring the other person?",
                                style = MaterialTheme.typography.labelSmall,
                                color = style.text2
                            )
                            Text(
                                text = "• Repair: If there was tension, what honest responsibility or boundary feels within your control?",
                                style = MaterialTheme.typography.labelSmall,
                                color = style.text2
                            )
                        }
                    }

                    Text("Optional friction tags", style = MaterialTheme.typography.labelSmall, color = style.text2)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        BecomingEngine.FRICTION_TAG_OPTIONS.forEach { tag ->
                            CairnSelectChip(
                                label = tag,
                                selected = tag in selectedTags,
                                onClick = {
                                    selectedTags = if (tag in selectedTags) selectedTags - tag else selectedTags + tag
                                }
                            )
                        }
                    }

                    Text("Did this pathway feel helpful?", style = MaterialTheme.typography.labelSmall, color = style.text2)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        BecomingEngine.FIT_RATING_OPTIONS.forEach { (key, label) ->
                            CairnSelectChip(
                                label = label,
                                selected = fitRating == key,
                                onClick = { fitRating = key },
                                isEmberHighlight = true
                            )
                        }
                    }

                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        CairnPrimaryButton(
                            onClick = {
                                onSubmitReview(
                                    "review",
                                    "done",
                                    contextLabel,
                                    diffMeaning,
                                    stillWanted,
                                    selectedTags.toList(),
                                    whatMadeEasier,
                                    whatGotInTheWay,
                                    whatLearned,
                                    whatToChange,
                                    gratitudeNote,
                                    fitRating
                                )
                                whatMadeEasier = ""
                                whatGotInTheWay = ""
                                whatLearned = ""
                                whatToChange = ""
                                gratitudeNote = ""
                                selectedTags = emptySet()
                            },
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                        ) { Text("Save Review", style = MaterialTheme.typography.labelMedium) }
                        CairnSecondaryButton(
                            onClick = {
                                onSubmitReview("review", "skipped_review", contextLabel, "", "", emptyList(), "", "", "", "", "", "unsure")
                            },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                        ) { Text("Skip Review", style = MaterialTheme.typography.labelMedium) }
                        CairnSecondaryButton(
                            onClick = onOpenReflect,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                        ) { Text("Open Reflect", style = MaterialTheme.typography.labelMedium) }
                    }
                }
            }

            "turning_points" -> {
                CairnSunkenBox {
                    Text(
                        text = "Narrative turning points (user-selected only)",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = style.emberText
                    )
                    Text(
                        text = "Only mark moments you genuinely consider meaningful shifts, boundaries, or returns.",
                        style = MaterialTheme.typography.labelSmall,
                        color = style.text2
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("learning" to "Learned", "boundary" to "Held Boundary", "return" to "Calm Return", "shift" to "Noticeable Shift").forEach { (k, lbl) ->
                            CairnSelectChip(label = lbl, selected = tpKind == k, onClick = { tpKind = k }, isEmberHighlight = true)
                        }
                    }
                    OutlinedTextField(
                        value = tpTitle,
                        onValueChange = { tpTitle = it },
                        label = { Text("Turning point title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = tpNote,
                        onValueChange = { tpNote = it },
                        label = { Text("What happened or shifted? (optional)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    CairnPrimaryButton(
                        onClick = {
                            onAddTurningPoint(tpTitle, tpNote, tpKind)
                            tpTitle = ""
                            tpNote = ""
                        }
                    ) { Text("Save Turning Point", style = MaterialTheme.typography.labelSmall) }

                    pathway.turningPoints.forEach { tp ->
                        HorizontalDivider(color = style.line)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text("${tp.dateStr} · ${tp.title}", style = MaterialTheme.typography.labelMedium, color = style.text)
                                if (tp.note.isNotBlank()) {
                                    Text(tp.note, style = MaterialTheme.typography.labelSmall, color = style.text2)
                                }
                            }
                            CairnSecondaryButton(onClick = { onDeleteTurningPoint(tp.id) }) {
                                Text("Remove", style = MaterialTheme.typography.labelSmall, color = style.danger)
                            }
                        }
                    }
                }
            }

            "experiment" -> {
                CairnSunkenBox {
                    Text(
                        text = "Personal experiment (not a clinical claim)",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = style.emberText
                    )
                    Text(
                        text = "Test one practical adjustment for a week and notice honestly whether it made real life easier.",
                        style = MaterialTheme.typography.labelSmall,
                        color = style.text2
                    )
                    OutlinedTextField(
                        value = expHypo,
                        onValueChange = { expHypo = it },
                        label = { Text("If I try... (e.g., practicing right after morning tea instead of 9 PM)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = expObs,
                        onValueChange = { expObs = it },
                        label = { Text("What I actually observed") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    CairnPrimaryButton(onClick = { onSaveExperiment(expHypo, expObs) }) {
                        Text("Save Experiment Note", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }

        if (logs.isNotEmpty()) {
            CairnSunkenBox {
                Text(
                    text = "RECENT HISTORY (${logs.size})",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text2
                )
                logs.take(8).forEach { entry ->
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "${entry.dateStr} · ${entry.outcome.replace('_', ' ')} (${entry.sizeUsed}${entry.contextLabel.takeIf { it.isNotBlank() }?.let { " · $it" } ?: ""}) · Fit: ${entry.fitRating}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                            color = style.text
                        )
                        if (entry.whatToChange.isNotBlank()) {
                            Text("Adjustment: ${entry.whatToChange}", style = MaterialTheme.typography.labelSmall, color = style.emberText)
                        } else if (entry.whatGotInTheWay.isNotBlank()) {
                            Text("Obstacle: ${entry.whatGotInTheWay}", style = MaterialTheme.typography.labelSmall, color = style.text2)
                        } else if (entry.gratitudeNote.isNotBlank()) {
                            Text("Savor: ${entry.gratitudeNote}", style = MaterialTheme.typography.labelSmall, color = style.ok)
                        }
                    }
                    HorizontalDivider(color = style.line)
                }
            }
        }
    }
}

@Composable
private fun BecomingSourcesTabBody() {
    val style = LocalSanctuaryStyle.current
    val cards = remember { BecomingEngine.buildEvidenceSourcesCatalog() }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        CairnSunkenBox(borderColor = style.lineStrong) {
            Text(
                text = "Evidence & scope transparency",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = style.emberText
            )
            Text(
                text = "Cairn separates controlled research reviews from practitioner books and university courses. Neuroplasticity explains why adult learning is possible — practicing habits does not guarantee love, career, health, or mood outcomes.",
                style = MaterialTheme.typography.bodySmall,
                color = style.text2
            )
        }

        CairnSunkenBox(borderColor = style.lineStrong) {
            Text(
                text = "Privacy, AI handoff & plugin boundaries",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = style.text2
            )
            Text(
                text = "• Private by default: Becoming reflections and Journal Hub notes stay local and offline. No automatic clinical, trauma, or personality inference is performed.",
                style = MaterialTheme.typography.labelSmall,
                color = style.text2
            )
            Text(
                text = "• Clear AI handoff: Any AI handoff requires explicit opt-in with an exact preview of exported context. Draft suggestions are validated locally before you confirm — no hidden API keys or silent edits.",
                style = MaterialTheme.typography.labelSmall,
                color = style.text2
            )
            Text(
                text = "• Plugin permissions: Plugins cannot read or write Becoming records or Journal Hub notes unless you grant named permissions for a reviewed version.",
                style = MaterialTheme.typography.labelSmall,
                color = style.text2
            )
        }

        CairnSunkenBox {
            Text(
                text = "Questions a skeptical reader should ask",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = style.text2
            )
            BecomingEngine.SKEPTIC_QUESTIONS.forEachIndexed { idx, q ->
                Text("${idx + 1}. $q", style = MaterialTheme.typography.labelSmall, color = style.text)
            }
        }

        CairnSunkenBox {
            Text(
                text = "Plain-language evidence glossary",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = style.text2
            )
            BecomingEngine.EVIDENCE_GLOSSARY.forEach { g ->
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(g.term, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = style.text)
                    Text(g.plainMeaning, style = MaterialTheme.typography.labelSmall, color = style.text2)
                    Text("Boundary: ${g.boundaryNote}", style = MaterialTheme.typography.labelSmall, color = style.emberText)
                }
                HorizontalDivider(color = style.line)
            }
        }

        cards.forEach { card ->
            CairnSunkenBox {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = card.title,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text,
                        modifier = Modifier.weight(1f).padding(end = 8.dp)
                    )
                    CairnTagBadge(text = card.evidenceStrength, isEmber = false)
                }
                Text(card.summary, style = MaterialTheme.typography.bodySmall, color = style.text2)
                Text("Scope: ${card.claimBoundary}", style = MaterialTheme.typography.labelSmall, color = style.emberText)
                Text("Source (${card.sourceType}): ${card.accessNote}", style = MaterialTheme.typography.labelSmall, color = style.text3)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BecomingPathwayEditorDialog(
    existing: BecomingPathway?,
    appState: AppState,
    defaultFocus: String,
    onDismiss: () -> Unit,
    onSave: (
        domainKey: String,
        domainName: String,
        icon: String,
        focus: String,
        valuesWhy: String,
        direction: String,
        boundary: String,
        futureSelf: String,
        revisionNote: String
    ) -> Unit
) {
    val style = LocalSanctuaryStyle.current
    val domainOptions = remember(appState.connectedDomains) {
        val seeds = RelationshipEngine.CANONICAL_DOMAIN_SEEDS
        appState.connectedDomains.orEmpty().ifEmpty {
            seeds.map { cfg ->
                com.selfcarehero.nativeapp.domain.TransformationDomain(
                    id = "domain_${cfg.key}",
                    key = cfg.key,
                    name = cfg.name,
                    icon = cfg.icon
                )
            }
        }
    }
    var selectedDomainKey by remember { mutableStateOf(existing?.domainKey ?: domainOptions.first().key) }
    var domainName by remember { mutableStateOf(existing?.domainName ?: domainOptions.first().name) }
    var icon by remember { mutableStateOf(existing?.icon ?: domainOptions.first().icon) }
    var focus by remember { mutableStateOf(existing?.meaningFocus ?: defaultFocus) }
    var direction by remember { mutableStateOf(existing?.directionStatement ?: "") }
    var valuesWhy by remember { mutableStateOf(existing?.valuesWhy ?: "") }
    var boundary by remember { mutableStateOf(existing?.boundaryNote ?: "") }
    val futureSelf = existing?.futureSelfNote ?: ""
    var revNote by remember { mutableStateOf("Adjusted wording") }
    var titleError by remember { mutableStateOf<String?>(null) }
    var guidedMode by remember { mutableStateOf(existing == null) }
    var guidedStep by remember { mutableIntStateOf(0) } // 0: area, 1: direction, 2: why/boundary, 3: review

    val isRel = BecomingEngine.isRelationshipDomainKey(selectedDomainKey, domainName)
    val relationshipControlFlag = remember(direction, valuesWhy) {
        BecomingEngine.detectRelationshipControlLanguage(direction, valuesWhy)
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (existing == null) "Identity Blueprint" else "Edit Becoming Pathway",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text,
                        modifier = Modifier.weight(1f).semantics { heading() }
                    )
                    CairnSecondaryButton(
                        onClick = { guidedMode = !guidedMode },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(if (guidedMode) "Full form" else "Guided steps", style = MaterialTheme.typography.labelSmall)
                    }
                }

                if (guidedMode) {
                    Text(
                        text = "Step ${guidedStep + 1} of 4 · Skip, choose 'Not sure', or edit freely anytime.",
                        style = MaterialTheme.typography.labelSmall,
                        color = style.text2
                    )
                }

                if (!guidedMode || guidedStep == 0) {
                    Text("Choose life area (or pick Other below)", style = MaterialTheme.typography.labelSmall, color = style.text2)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        domainOptions.take(8).forEach { dom ->
                            CairnSelectChip(
                                label = dom.name,
                                selected = selectedDomainKey == dom.key,
                                onClick = {
                                    selectedDomainKey = dom.key
                                    domainName = dom.name
                                    icon = dom.icon
                                },
                                isEmberHighlight = true
                            )
                        }
                        CairnSelectChip(
                            label = "Other",
                            selected = selectedDomainKey == "custom",
                            onClick = {
                                selectedDomainKey = "custom"
                                domainName = ""
                            }
                        )
                        CairnSelectChip(
                            label = "Not sure",
                            selected = selectedDomainKey == "exploring",
                            onClick = {
                                selectedDomainKey = "exploring"
                                domainName = "Exploring Gently"
                            }
                        )
                    }
                    OutlinedTextField(
                        value = domainName,
                        onValueChange = { domainName = it },
                        label = { Text("Life area label") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (!guidedMode || guidedStep == 1) {
                    Text("Optional starter phrasing", style = MaterialTheme.typography.labelSmall, color = style.text2)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        BecomingEngine.IDENTITY_TEMPLATE_STARTERS.forEach { starter ->
                            CairnSelectChip(
                                label = starter.trim(),
                                selected = direction.startsWith(starter),
                                onClick = {
                                    direction = starter
                                    if (titleError != null) titleError = null
                                },
                                isEmberHighlight = true
                            )
                        }
                    }
                    OutlinedTextField(
                        value = direction,
                        onValueChange = {
                            direction = it
                            if (titleError != null) titleError = null
                        },
                        label = { Text("Direction in your own words") },
                        isError = titleError != null,
                        supportingText = titleError?.let { msg -> { Text(msg, color = style.danger) } },
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (isRel || relationshipControlFlag) {
                        CairnSunkenBox(borderColor = style.warn.copy(alpha = 0.6f)) {
                            Text(
                                text = if (relationshipControlFlag) {
                                    "Notice: this reads like trying to steer another person's reaction. Reframe it around your own communication, boundaries, or care."
                                } else {
                                    "Keep relationship practices anchored in your own listening, honesty, and boundaries — never another person's response."
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = style.warn
                            )
                        }
                    }
                }

                if (!guidedMode || guidedStep == 2) {
                    Text("Primary meaning lens (optional)", style = MaterialTheme.typography.labelSmall, color = style.text2)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        BecomingEngine.MEANING_FOCUSES.forEach { (k, label) ->
                            CairnSelectChip(
                                label = label,
                                selected = focus == k,
                                onClick = { focus = k },
                                isEmberHighlight = true
                            )
                        }
                    }
                    OutlinedTextField(
                        value = valuesWhy,
                        onValueChange = { valuesWhy = it },
                        label = { Text("Why this matters to you (optional)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = boundary,
                        onValueChange = { boundary = it },
                        label = { Text("What I will NOT sacrifice (optional)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (!guidedMode || guidedStep == 3) {
                    if (guidedMode) {
                        CairnSunkenBox {
                            Text("Life area: ${domainName.ifBlank { "(choose a name)" }}", style = MaterialTheme.typography.labelMedium, color = style.text)
                            Text("Direction: ${direction.ifBlank { "(add a short phrase)" }}", style = MaterialTheme.typography.bodySmall, color = style.text2)
                            if (valuesWhy.isNotBlank()) Text("Why: $valuesWhy", style = MaterialTheme.typography.labelSmall, color = style.text2)
                            if (boundary.isNotBlank()) Text("Boundary: $boundary", style = MaterialTheme.typography.labelSmall, color = style.emberText)
                        }
                    }
                    if (existing != null) {
                        OutlinedTextField(
                            value = revNote,
                            onValueChange = { revNote = it },
                            label = { Text("Revision note") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                if (guidedMode) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        if (guidedStep > 0) {
                            CairnSecondaryButton(onClick = { guidedStep -= 1 }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text("Back") }
                        } else {
                            CairnSecondaryButton(onClick = onDismiss, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text("Cancel") }
                        }
                        if (guidedStep < 3) {
                            CairnSecondaryButton(
                                onClick = {
                                    if (guidedStep == 1 && direction.isBlank()) {
                                        direction = "I'm not sure yet — exploring gently"
                                    }
                                    guidedStep += 1
                                },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) { Text("Skip") }
                            CairnPrimaryButton(
                                onClick = { guidedStep += 1 },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) { Text("Next") }
                        } else {
                            CairnPrimaryButton(
                                onClick = {
                                    val check = BecomingEngine.validatePathwayDraft(domainName, direction, valuesWhy, boundary)
                                    if (!check.ok) {
                                        titleError = check.error
                                        guidedStep = if (domainName.trim().isEmpty()) 0 else 1
                                    } else {
                                        onSave(selectedDomainKey, domainName, icon, focus, valuesWhy, direction, boundary, futureSelf, revNote)
                                    }
                                },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) { Text("Save") }
                        }
                    }
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        CairnSecondaryButton(onClick = onDismiss, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text("Cancel") }
                        CairnPrimaryButton(
                            onClick = {
                                val check = BecomingEngine.validatePathwayDraft(domainName, direction, valuesWhy, boundary)
                                if (!check.ok) {
                                    titleError = check.error
                                } else {
                                    onSave(selectedDomainKey, domainName, icon, focus, valuesWhy, direction, boundary, futureSelf, revNote)
                                }
                            },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) { Text("Save") }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BecomingExtendedDetailsDialog(
    pathway: BecomingPathway,
    onDismiss: () -> Unit,
    onSave: (
        roles: List<String>,
        cues: List<String>,
        strengths: String,
        examples: String,
        notThis: String,
        tensions: String,
        support: String,
        outcomeLabel: String,
        outcomeTarget: Int,
        cadenceDays: Int
    ) -> Unit
) {
    val style = LocalSanctuaryStyle.current
    var selectedRoles by remember { mutableStateOf(pathway.roleContexts.toSet()) }
    var cuesCsv by remember { mutableStateOf(pathway.contextCues.joinToString(", ")) }
    var strengths by remember { mutableStateOf(pathway.strengthsNote) }
    var examples by remember { mutableStateOf(pathway.personalExamples) }
    var notThis by remember { mutableStateOf(pathway.notThisDistinction) }
    var tensions by remember { mutableStateOf(pathway.identityTensionNote) }
    var support by remember { mutableStateOf(pathway.socialSupportNote) }
    var outcomeLabel by remember { mutableStateOf(pathway.userOutcomeLabel) }
    var outcomeTarget by remember { mutableStateOf(pathway.userOutcomeTargetPerWeek.toString()) }
    var cadenceDays by remember { mutableStateOf(pathway.reviewCadenceDays.toString()) }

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
                    text = "Context, Nuance & Outcomes",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text,
                    modifier = Modifier.semantics { heading() }
                )
                Text("Where or in which roles does this matter?", style = MaterialTheme.typography.labelSmall, color = style.text2)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    BecomingEngine.ROLE_CONTEXT_OPTIONS.forEach { rc ->
                        CairnSelectChip(
                            label = rc,
                            selected = rc in selectedRoles,
                            onClick = {
                                selectedRoles = if (rc in selectedRoles) selectedRoles - rc else selectedRoles + rc
                            },
                            isEmberHighlight = true
                        )
                    }
                }
                OutlinedTextField(
                    value = strengths,
                    onValueChange = { strengths = it },
                    label = { Text("Strengths you already have here (optional)") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = examples,
                    onValueChange = { examples = it },
                    label = { Text("Past real examples where you showed this") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notThis,
                    onValueChange = { notThis = it },
                    label = { Text("What this is NOT (e.g., calm, not perfectionism)") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = tensions,
                    onValueChange = { tensions = it },
                    label = { Text("Competing priority / tension note (optional)") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = support,
                    onValueChange = { support = it },
                    label = { Text("Who helps make this environment easier? (optional)") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = cuesCsv,
                    onValueChange = { cuesCsv = it },
                    label = { Text("Context cues (comma-separated, optional)") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = outcomeLabel,
                    onValueChange = { outcomeLabel = it },
                    label = { Text("User-defined outcome milestone (optional)") },
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = outcomeTarget,
                        onValueChange = { outcomeTarget = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Times / week") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = cadenceDays,
                        onValueChange = { cadenceDays = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Review every N days") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    CairnSecondaryButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Cancel") }
                    CairnPrimaryButton(
                        onClick = {
                            onSave(
                                selectedRoles.toList(),
                                cuesCsv.split(",").map { it.trim() }.filter { it.isNotBlank() },
                                strengths,
                                examples,
                                notThis,
                                tensions,
                                support,
                                outcomeLabel,
                                (outcomeTarget.toIntOrNull() ?: 3).coerceIn(1, 7),
                                (cadenceDays.toIntOrNull() ?: 7).coerceIn(3, 60)
                            )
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
private fun BecomingPracticeEditorDialog(
    pathway: BecomingPathway,
    existing: BecomingPractice?,
    appState: AppState,
    onDismiss: () -> Unit,
    onSave: (BecomingPractice) -> Unit
) {
    val style = LocalSanctuaryStyle.current
    var title by remember { mutableStateOf(existing?.title ?: "") }
    var minimumAction by remember { mutableStateOf(existing?.minimumAction ?: "") }
    var standardAction by remember { mutableStateOf(existing?.standardAction ?: "") }
    var stretchAction by remember { mutableStateOf(existing?.stretchAction ?: "") }
    var planBAction by remember { mutableStateOf(existing?.planBAction ?: "") }
    var goodEnough by remember { mutableStateOf(existing?.goodEnoughDefinition ?: "") }
    var cueText by remember { mutableStateOf(existing?.cueText ?: "") }
    var weeklyTargetStr by remember { mutableStateOf((existing?.weeklyTargetCount ?: 3).toString()) }
    var durationStr by remember { mutableStateOf((existing?.durationMinutes ?: 10).toString()) }
    var barrier by remember { mutableStateOf(existing?.comBBarrier ?: "none") }
    var woopWish by remember { mutableStateOf(existing?.woopWish ?: "") }
    var woopOutcome by remember { mutableStateOf(existing?.woopOutcome ?: "") }
    var woopObstacle by remember { mutableStateOf(existing?.woopObstacle ?: "") }
    var woopPlan by remember { mutableStateOf(existing?.woopPlan ?: "") }
    var linkedSkillId by remember { mutableStateOf(existing?.linkedSkillId) }
    var nameError by remember { mutableStateOf<String?>(null) }

    val availableSkills = remember(appState.nodes) { appState.nodes.filter { it.p != "0" }.take(6) }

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
                    text = if (existing == null) "Add Observable Practice" else "Edit Practice",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text,
                    modifier = Modifier.semantics { heading() }
                )
                Text("For ${pathway.domainName}", style = MaterialTheme.typography.labelSmall, color = style.text2)

                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it
                        if (nameError != null) nameError = null
                    },
                    label = { Text("Practice name") },
                    singleLine = true,
                    isError = nameError != null,
                    supportingText = nameError?.let { msg -> { Text(msg, color = style.danger) } },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = minimumAction,
                    onValueChange = { minimumAction = it },
                    label = { Text("Smaller fallback version (optional, any length)") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = standardAction,
                    onValueChange = { standardAction = it },
                    label = { Text("Standard version") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = goodEnough,
                    onValueChange = { goodEnough = it },
                    label = { Text("'Good enough' definition (optional)") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = stretchAction,
                    onValueChange = { stretchAction = it },
                    label = { Text("Stretch version (optional)") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = planBAction,
                    onValueChange = { planBAction = it },
                    label = { Text("Plan B (disrupted/travel day fallback, optional)") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = cueText,
                    onValueChange = { cueText = it },
                    label = { Text("When / Cue (e.g., After morning coffee)") },
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = weeklyTargetStr,
                        onValueChange = { weeklyTargetStr = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Times / week (1-7)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = durationStr,
                        onValueChange = { durationStr = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Minutes") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }

                if (availableSkills.isNotEmpty()) {
                    Text("Attach to Skill / Habit (optional)", style = MaterialTheme.typography.labelSmall, color = style.text2)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        availableSkills.forEach { sk ->
                            CairnSelectChip(
                                label = sk.n,
                                selected = linkedSkillId == sk.id,
                                onClick = { linkedSkillId = if (linkedSkillId == sk.id) null else sk.id },
                                isEmberHighlight = true
                            )
                        }
                    }
                }

                Text("Main barrier (COM-B, optional)", style = MaterialTheme.typography.labelSmall, color = style.text2)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    BecomingEngine.COM_B_OPTIONS.forEach { (k, label) ->
                        CairnSelectChip(
                            label = label.substringBefore(" ·"),
                            selected = barrier == k,
                            onClick = { barrier = k },
                            isEmberHighlight = true
                        )
                    }
                }

                OutlinedTextField(
                    value = woopWish,
                    onValueChange = { woopWish = it },
                    label = { Text("WOOP Wish (optional)") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = woopOutcome,
                    onValueChange = { woopOutcome = it },
                    label = { Text("WOOP Best realistic outcome (optional)") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = woopObstacle,
                    onValueChange = { woopObstacle = it },
                    label = { Text("WOOP Main inner obstacle (optional)") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = woopPlan,
                    onValueChange = { woopPlan = it },
                    label = { Text("If obstacle happens, then I will... (optional)") },
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    CairnSecondaryButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Cancel") }
                    CairnPrimaryButton(
                        onClick = {
                            val dur = durationStr.toIntOrNull() ?: 10
                            val targetW = (weeklyTargetStr.toIntOrNull() ?: 3).coerceIn(1, 7)
                            val check = BecomingEngine.validatePracticeDraft(title, minimumAction, standardAction, dur)
                            if (!check.ok) {
                                nameError = check.error
                            } else {
                                onSave(
                                    (existing ?: BecomingPractice()).copy(
                                        id = existing?.id.orEmpty(),
                                        title = title,
                                        minimumAction = minimumAction,
                                        standardAction = standardAction,
                                        stretchAction = stretchAction,
                                        planBAction = planBAction,
                                        goodEnoughDefinition = goodEnough,
                                        cueText = cueText,
                                        weeklyTargetCount = targetW,
                                        frequencyLabel = "${targetW}x/week · flexible",
                                        durationMinutes = dur,
                                        comBBarrier = barrier,
                                        woopWish = woopWish,
                                        woopOutcome = woopOutcome,
                                        woopObstacle = woopObstacle,
                                        woopPlan = woopPlan,
                                        linkedSkillId = linkedSkillId
                                    )
                                )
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
private fun BecomingFutureSelfDialog(
    pathway: BecomingPathway,
    onLeaveNow: () -> Unit,
    onSave: (note: String, snapshot: String, letter: String, reviewDate: String?) -> Unit
) {
    val style = LocalSanctuaryStyle.current
    var noteDraft by remember { mutableStateOf(pathway.futureSelfNote) }
    var snapshotDraft by remember { mutableStateOf(pathway.futureSelfSnapshot) }
    var letterDraft by remember { mutableStateOf(pathway.futureSelfLetter) }
    var reviewDate by remember { mutableStateOf(pathway.futureSelfLetterReviewDate ?: DateTimeUtils.addDays(DateTimeUtils.todayStr(), 30)) }

    Dialog(onDismissRequest = onLeaveNow) {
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Optional Future-Self Exercise",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text,
                        modifier = Modifier.weight(1f).semantics { heading() }
                    )
                    CairnSecondaryButton(
                        onClick = onLeaveNow,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) { Text("Leave Exercise", style = MaterialTheme.typography.labelSmall) }
                }
                Text(
                    text = "Evidence on Best-Possible-Self writing is mixed — it helps some people and feels pressuring for others. Pair any future picture with a realistic small step, and leave anytime.",
                    style = MaterialTheme.typography.labelSmall,
                    color = style.text2
                )
                OutlinedTextField(
                    value = snapshotDraft,
                    onValueChange = { snapshotDraft = it },
                    label = { Text("Grounded 1-month snapshot in ${pathway.domainName}") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = noteDraft,
                    onValueChange = { noteDraft = it },
                    label = { Text("One realistic present action connected to this snapshot") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = letterDraft,
                    onValueChange = { letterDraft = it },
                    label = { Text("Short encouraging note to revisit later (optional)") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = reviewDate,
                    onValueChange = { reviewDate = it },
                    label = { Text("Revisit date (YYYY-MM-DD, optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    CairnSecondaryButton(onClick = onLeaveNow, modifier = Modifier.weight(1f)) {
                        Text("Leave Exercise", style = MaterialTheme.typography.labelSmall)
                    }
                    CairnPrimaryButton(
                        onClick = { onSave(noteDraft, snapshotDraft, letterDraft, reviewDate.ifBlank { null }) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Save Note", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BecomingMentalRehearsalDialog(
    pathway: BecomingPathway,
    onSaveScript: (BecomingRehearsalScript) -> Unit,
    onLeave: () -> Unit
) {
    val style = LocalSanctuaryStyle.current
    val initial = pathway.rehearsalScript ?: BecomingRehearsalScript(
        situation = pathway.practices.firstOrNull { !it.isArchived }?.cueText.orEmpty(),
        chosenResponse = pathway.practices.firstOrNull { !it.isArchived }?.standardAction.orEmpty(),
        likelyDifficulty = pathway.practices.firstOrNull { !it.isArchived }?.woopObstacle.orEmpty(),
        flexibleResponse = pathway.practices.firstOrNull { !it.isArchived }?.planBAction.orEmpty()
    )
    var editing by remember { mutableStateOf(initial.situation.isBlank() && initial.chosenResponse.isBlank()) }
    var situation by remember { mutableStateOf(initial.situation) }
    var realisticScene by remember { mutableStateOf(initial.realisticScene) }
    var chosenResponse by remember { mutableStateOf(initial.chosenResponse) }
    var likelyDifficulty by remember { mutableStateOf(initial.likelyDifficulty) }
    var flexibleResponse by remember { mutableStateOf(initial.flexibleResponse) }
    var takeaway by remember { mutableStateOf(initial.takeaway) }
    var includeGrounding by remember { mutableStateOf(initial.includeGrounding) }
    var durationMinutes by remember { mutableIntStateOf(initial.durationMinutes.coerceIn(1, 15)) }
    var scriptError by remember { mutableStateOf<String?>(null) }

    var running by remember { mutableStateOf(false) }
    var paused by remember { mutableStateOf(false) }
    var stepIndex by remember { mutableIntStateOf(0) }
    var remainingSeconds by remember { mutableIntStateOf(durationMinutes * 60) }

    val draftScript = remember(situation, realisticScene, chosenResponse, likelyDifficulty, flexibleResponse, takeaway, includeGrounding, durationMinutes) {
        BecomingRehearsalScript(
            situation = situation,
            realisticScene = realisticScene,
            chosenResponse = chosenResponse,
            likelyDifficulty = likelyDifficulty,
            flexibleResponse = flexibleResponse,
            takeaway = takeaway,
            includeGrounding = includeGrounding,
            durationMinutes = durationMinutes
        )
    }
    val steps = remember(draftScript, includeGrounding) {
        BecomingEngine.buildRehearsalSteps(draftScript, includeGrounding)
    }
    val safeStepIdx = stepIndex.coerceIn(0, (steps.size - 1).coerceAtLeast(0))

    LaunchedEffect(running, paused, durationMinutes) {
        if (!running || paused) return@LaunchedEffect
        while (running && !paused && remainingSeconds > 0) {
            delay(1_000L)
            remainingSeconds -= 1
        }
        if (remainingSeconds <= 0) {
            running = false
            paused = false
        }
    }

    Dialog(onDismissRequest = onLeave) {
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Optional Mental Rehearsal",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text,
                        modifier = Modifier.weight(1f).semantics { heading() }
                    )
                    CairnSecondaryButton(
                        onClick = onLeave,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) { Text("Leave", style = MaterialTheme.typography.labelSmall) }
                }
                Text(
                    text = "Readable text-only walk-through. No breathing exercise required, no audio recorded, leave anytime.",
                    style = MaterialTheme.typography.labelSmall,
                    color = style.text2
                )

                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(1, 3, 5, 10).forEach { mins ->
                        CairnSelectChip(
                            label = "${mins}m",
                            selected = durationMinutes == mins,
                            onClick = {
                                durationMinutes = mins
                                if (!running) remainingSeconds = mins * 60
                            },
                            isEmberHighlight = true
                        )
                    }
                    CairnSelectChip(
                        label = if (includeGrounding) "Grounding step: On" else "Skip breathing / grounding",
                        selected = includeGrounding,
                        onClick = {
                            includeGrounding = !includeGrounding
                            stepIndex = 0
                        }
                    )
                }

                if (editing) {
                    OutlinedTextField(
                        value = situation,
                        onValueChange = { situation = it; scriptError = null },
                        label = { Text("Real situation") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = realisticScene,
                        onValueChange = { realisticScene = it; scriptError = null },
                        label = { Text("Realistic version of the moment (optional)") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = chosenResponse,
                        onValueChange = { chosenResponse = it; scriptError = null },
                        label = { Text("Chosen response") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = likelyDifficulty,
                        onValueChange = { likelyDifficulty = it; scriptError = null },
                        label = { Text("Likely difficulty or snag (optional)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = flexibleResponse,
                        onValueChange = { flexibleResponse = it; scriptError = null },
                        label = { Text("Flexible Plan B response (optional)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = takeaway,
                        onValueChange = { takeaway = it; scriptError = null },
                        label = { Text("Short closing takeaway (optional)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    scriptError?.let { err ->
                        Text(err, style = MaterialTheme.typography.labelSmall, color = style.danger)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        CairnSecondaryButton(
                            onClick = { editing = false },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) { Text("Walk through") }
                        CairnPrimaryButton(
                            onClick = {
                                val check = BecomingEngine.validateRehearsalScript(draftScript)
                                if (!check.ok) {
                                    scriptError = check.error
                                } else {
                                    onSaveScript(draftScript)
                                    editing = false
                                }
                            },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) { Text("Save Script") }
                    }
                } else {
                    val step = steps[safeStepIdx]
                    val mm = remainingSeconds / 60
                    val ss = remainingSeconds % 60
                    CairnSunkenBox(borderColor = style.lineStrong) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Step ${safeStepIdx + 1}/${steps.size} · ${step.title}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = style.emberText,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "${mm}:${ss.toString().padStart(2, '0')}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                                color = style.text2
                            )
                        }
                        Text(step.prompt, style = MaterialTheme.typography.labelSmall, color = style.text2)
                        Text(step.textContent, style = MaterialTheme.typography.bodyMedium, color = style.text)
                    }

                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (!running) {
                            CairnPrimaryButton(
                                onClick = {
                                    remainingSeconds = durationMinutes * 60
                                    running = true
                                    paused = false
                                },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) { Text("Start", style = MaterialTheme.typography.labelSmall) }
                        } else {
                            CairnPrimaryButton(
                                onClick = { paused = !paused },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) { Text(if (paused) "Resume" else "Pause", style = MaterialTheme.typography.labelSmall) }
                            CairnSecondaryButton(
                                onClick = {
                                    running = false
                                    paused = false
                                    remainingSeconds = durationMinutes * 60
                                },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) { Text("Stop", style = MaterialTheme.typography.labelSmall) }
                        }
                        if (safeStepIdx < steps.lastIndex) {
                            CairnSecondaryButton(
                                onClick = { stepIndex = safeStepIdx + 1 },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) { Text(if (step.isOptional) "Skip step" else "Next step", style = MaterialTheme.typography.labelSmall) }
                        } else {
                            CairnSecondaryButton(
                                onClick = {
                                    onSaveScript(draftScript)
                                    onLeave()
                                },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) { Text("Finish & Save", style = MaterialTheme.typography.labelSmall) }
                        }
                        if (safeStepIdx > 0) {
                            CairnSecondaryButton(
                                onClick = { stepIndex = safeStepIdx - 1 },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) { Text("Previous", style = MaterialTheme.typography.labelSmall) }
                        }
                        CairnSecondaryButton(
                            onClick = { editing = true; running = false; paused = false },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) { Text("Edit script", style = MaterialTheme.typography.labelSmall) }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun BecomingPatternPauseDialog(
    pathway: BecomingPathway?,
    appState: AppState,
    viewModel: SanctuaryViewModel,
    onOpenBecoming: () -> Unit,
    onOpenReflect: () -> Unit,
    onDismiss: () -> Unit
) {
    val style = LocalSanctuaryStyle.current
    var selectedFeeling by remember { mutableStateOf<String?>(null) }
    var customFeeling by remember { mutableStateOf("") }
    var showTrustedNote by remember { mutableStateOf(false) }

    val linkedGuide = remember(appState.fieldbookGuides, pathway?.id) {
        if (pathway != null) FieldbookEngine.findGuidesForPathway(appState, pathway.id).firstOrNull()
        else appState.fieldbookGuides.orEmpty().firstOrNull()
    }
    val smallPractice = pathway?.practices?.firstOrNull { !it.isArchived }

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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Pause and choose",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text,
                        modifier = Modifier.weight(1f).semantics { heading() }
                    )
                    CairnSecondaryButton(
                        onClick = onDismiss,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) { Text("Leave", style = MaterialTheme.typography.labelSmall) }
                }

                Text(
                    text = "Optional feeling label (skip freely — no breathwork required)",
                    style = MaterialTheme.typography.labelSmall,
                    color = style.text2
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    BecomingEngine.PATTERN_PAUSE_FEELING_LABELS.forEach { lbl ->
                        CairnSelectChip(
                            label = lbl,
                            selected = selectedFeeling == lbl,
                            onClick = { selectedFeeling = if (selectedFeeling == lbl) null else lbl },
                            isEmberHighlight = true
                        )
                    }
                    CairnSelectChip(
                        label = "Other",
                        selected = selectedFeeling == "Other",
                        onClick = { selectedFeeling = if (selectedFeeling == "Other") null else "Other" }
                    )
                }
                if (selectedFeeling == "Other") {
                    OutlinedTextField(
                        value = customFeeling,
                        onValueChange = { customFeeling = it },
                        label = { Text("Your own word (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Text(
                    text = "What would help in the next few minutes?",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = style.text
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (pathway != null && smallPractice != null) {
                        CairnPrimaryButton(
                            onClick = {
                                val feelingNote = when (selectedFeeling) {
                                    "Other" -> customFeeling.trim()
                                    null, "Not sure" -> ""
                                    else -> selectedFeeling.orEmpty()
                                }
                                viewModel.recordBecomingPracticeAction(
                                    pathwayId = pathway.id,
                                    practiceId = smallPractice.id,
                                    actionType = "adapted",
                                    sizeUsed = "minimum",
                                    note = feelingNote
                                )
                                onDismiss()
                            },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) { Text("Try a small action: ${smallPractice.title}", style = MaterialTheme.typography.labelSmall) }
                    } else {
                        CairnSecondaryButton(
                            onClick = {
                                onDismiss()
                                onOpenBecoming()
                            },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) { Text("Open Becoming Studio", style = MaterialTheme.typography.labelSmall) }
                    }

                    if (linkedGuide != null) {
                        CairnSecondaryButton(
                            onClick = {
                                viewModel.openFieldbook(linkedGuide.id)
                                onDismiss()
                            },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) { Text("Open linked guide: ${linkedGuide.title}", style = MaterialTheme.typography.labelSmall) }
                    }

                    CairnSecondaryButton(
                        onClick = {
                            onDismiss()
                            onOpenReflect()
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) { Text("Write a private reflection", style = MaterialTheme.typography.labelSmall) }

                    CairnSecondaryButton(
                        onClick = { showTrustedNote = !showTrustedNote },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) { Text("Reach out to someone I trust", style = MaterialTheme.typography.labelSmall) }

                    if (showTrustedNote) {
                        CairnSunkenBox(borderColor = style.lineStrong) {
                            Text(
                                text = "Sending a short message to a friend, family member, or professional you trust can take pressure off. If you are in immediate danger, contact your local emergency services.",
                                style = MaterialTheme.typography.labelSmall,
                                color = style.text2
                            )
                        }
                    }

                    CairnSecondaryButton(
                        onClick = onDismiss,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) { Text("Leave for now", style = MaterialTheme.typography.labelSmall) }
                }
            }
        }
    }
}
