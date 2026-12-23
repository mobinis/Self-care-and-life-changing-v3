package com.selfcarehero.nativeapp.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.selfcarehero.nativeapp.domain.MONEY_NON_ADVISORY_NOTICE
import com.selfcarehero.nativeapp.domain.MoneyContentStage
import com.selfcarehero.nativeapp.domain.MoneyCurrencyHelper
import com.selfcarehero.nativeapp.domain.MoneyDeliveryStatus
import com.selfcarehero.nativeapp.domain.MoneyForecastInputs
import com.selfcarehero.nativeapp.domain.MoneyLeadStage
import com.selfcarehero.nativeapp.domain.MoneyOpportunityScorecard
import com.selfcarehero.nativeapp.domain.MoneyPillarCurriculumCatalog
import com.selfcarehero.nativeapp.domain.MoneyPillarEngine
import com.selfcarehero.nativeapp.domain.MoneyPillarState
import com.selfcarehero.nativeapp.domain.MoneyTxStatus
import com.selfcarehero.nativeapp.domain.MoneyUnitEconomicsInputs
import com.selfcarehero.nativeapp.domain.MoneyVentureModelKind
import com.selfcarehero.nativeapp.domain.MoneyVentureStatus
import com.selfcarehero.nativeapp.domain.MoneyWipTransitionResult
import com.selfcarehero.nativeapp.ui.SanctuaryViewModel
import com.selfcarehero.nativeapp.ui.addMoneyClientDelivery
import com.selfcarehero.nativeapp.ui.addMoneyContentItem
import com.selfcarehero.nativeapp.ui.addMoneyLead
import com.selfcarehero.nativeapp.ui.addMoneyMilestone
import com.selfcarehero.nativeapp.ui.addMoneyOffer
import com.selfcarehero.nativeapp.ui.addMoneyPortfolioItem
import com.selfcarehero.nativeapp.ui.advanceMoneyLeadStage
import com.selfcarehero.nativeapp.ui.components.CairnCard
import com.selfcarehero.nativeapp.ui.components.CairnEditorialDivider
import com.selfcarehero.nativeapp.ui.components.CairnPrimaryButton
import com.selfcarehero.nativeapp.ui.components.CairnProgressTrack
import com.selfcarehero.nativeapp.ui.components.CairnSecondaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSelectChip
import com.selfcarehero.nativeapp.ui.components.CairnSunkenBox
import com.selfcarehero.nativeapp.ui.components.CairnTagBadge
import com.selfcarehero.nativeapp.ui.convertMoneyWonLeadToDelivery
import com.selfcarehero.nativeapp.ui.createMoneyVenture
import com.selfcarehero.nativeapp.ui.deleteMoneyDeliveryPreservingLedger
import com.selfcarehero.nativeapp.ui.deleteMoneyVenturePreservingLedger
import com.selfcarehero.nativeapp.ui.logMoneyDeliveryToLedger
import com.selfcarehero.nativeapp.ui.saveMoneyFxReferenceRate
import com.selfcarehero.nativeapp.ui.saveMoneyProgrammeRetro
import com.selfcarehero.nativeapp.ui.saveMoneySelfAssessment
import com.selfcarehero.nativeapp.ui.scheduleMoneyFocusBlock
import com.selfcarehero.nativeapp.ui.selectMoneyProgramme
import com.selfcarehero.nativeapp.ui.selectMoneyTab
import com.selfcarehero.nativeapp.ui.selectMoneyTrackAndLesson
import com.selfcarehero.nativeapp.ui.selectMoneyVenture
import com.selfcarehero.nativeapp.ui.toggleMoneyBiasCheck
import com.selfcarehero.nativeapp.ui.toggleMoneyMilestoneAchieved
import com.selfcarehero.nativeapp.ui.toggleMoneyProgrammeMilestone
import com.selfcarehero.nativeapp.ui.trySetMoneyVentureStatus
import com.selfcarehero.nativeapp.ui.updateMoneyContentStage
import com.selfcarehero.nativeapp.ui.updateMoneyDeliveryStatus
import com.selfcarehero.nativeapp.ui.updateMoneyForecastInputs
import com.selfcarehero.nativeapp.ui.updateMoneyUnitEconomicsInputs
import com.selfcarehero.nativeapp.ui.updateMoneyVentureOperations
import com.selfcarehero.nativeapp.ui.updateMoneyVentureScorecard
import com.selfcarehero.nativeapp.ui.theme.LocalSanctuaryStyle
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun MoneyModelsTab(money: MoneyPillarState, viewModel: SanctuaryViewModel) {
    val style = LocalSanctuaryStyle.current
    val pal = style.categoryPalette("systems")
    val wealthPal = style.categoryPalette("knowledge")
    var selectedGroup by remember { mutableStateOf("All") }
    val groups = listOf("All", "Career", "Services", "Agencies", "Products", "Distribution", "Commerce")
    val filteredPlaybooks = remember(selectedGroup) {
        if (selectedGroup == "All") {
            MoneyPillarCurriculumCatalog.businessModelPlaybooks
        } else {
            MoneyPillarCurriculumCatalog.businessModelPlaybooks.filter { it.kind.group == selectedGroup }
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item(key = "models-intro") {
            CairnSunkenBox {
                Text(
                    "Compare income & business models honestly — zero invented earnings claims. Start any model as Evaluating before committing money or hours.",
                    style = MaterialTheme.typography.bodySmall,
                    color = style.text2
                )
            }
        }
        item(key = "models-filter") {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(groups, key = { it }) { g ->
                    CairnSelectChip(label = g, selected = selectedGroup == g, onClick = { selectedGroup = g })
                }
            }
        }
        items(filteredPlaybooks, key = { it.kind.id }) { pb ->
            CairnCard(borderColor = pal.border) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(pb.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = style.text, modifier = Modifier.weight(1f))
                    CairnTagBadge(text = pb.capitalProfile, tint = pal.ink, background = pal.soft, border = pal.border)
                }
                Text(pb.tagline, style = MaterialTheme.typography.bodySmall, color = style.text)
                Text("Category: ${pb.kind.group} · Signal timeline: ${pb.timeToFirstSignal}", style = MaterialTheme.typography.labelSmall, color = style.text2)
                Text("Prerequisites: ${pb.prerequisites.joinToString(" · ")}", style = MaterialTheme.typography.labelSmall, color = style.text)
                Text("Validation: ${pb.validationSteps.joinToString(" · ")}", style = MaterialTheme.typography.labelSmall, color = style.text)
                Text("Unit Economics Focus: ${pb.unitEconomicsFocus.joinToString(" · ")}", style = MaterialTheme.typography.labelSmall, color = style.text2)
                Text("Risks: ${pb.commonRisks.joinToString(" · ")}", style = MaterialTheme.typography.labelSmall, color = style.text2)
                CairnSunkenBox {
                    Text("Honest Caveat: ${pb.honestCaveat}", style = MaterialTheme.typography.labelSmall, color = style.text2)
                }
                CairnSecondaryButton(
                    onClick = {
                        viewModel.createMoneyVenture(
                            name = pb.title,
                            modelKind = pb.kind,
                            currencyCode = money.primaryCurrencyCode,
                            problemStatement = pb.tagline
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Start Evaluating as Venture")
                }
            }
        }
        item(key = "models-wealth-edu") {
            CairnCard(borderColor = wealthPal.border) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Investing Education & Long-Term Wealth", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = style.text, modifier = Modifier.weight(1f))
                    CairnTagBadge(text = "Educational", tint = wealthPal.ink, background = wealthPal.soft, border = wealthPal.border)
                }
                Text(
                    "Build risk awareness, time-horizon matching, diversification literacy, fee discipline, and scam detection before ever deploying spare capital.",
                    style = MaterialTheme.typography.bodySmall,
                    color = style.text2
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    CairnSelectChip(
                        label = "Open Track 7 Lessons",
                        selected = false,
                        onClick = {
                            viewModel.selectMoneyTrackAndLesson("trk_wealth")
                            viewModel.selectMoneyTab("learn")
                        }
                    )
                    CairnSelectChip(
                        label = "45-Day Wealth Literacy Path",
                        selected = false,
                        onClick = {
                            viewModel.selectMoneyProgramme("prog_wealth_literacy_45d")
                            viewModel.selectMoneyTab("programs")
                        }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun MoneyProgramsTab(money: MoneyPillarState, viewModel: SanctuaryViewModel) {
    val style = LocalSanctuaryStyle.current
    val activeProg = money.activePathwayId.takeIf { it.isNotBlank() }?.let { MoneyPillarCurriculumCatalog.programmeById(it) }
    val progState = activeProg?.let { money.programmeProgress[it.id] }
    val doneIds = progState?.completedMilestoneIds.orEmpty().toSet()

    var retroClients by remember(activeProg?.id, progState?.retroClientsWon) {
        mutableStateOf((progState?.retroClientsWon ?: 0).toString())
    }
    var retroRevenue by remember(activeProg?.id, progState?.retroRevenueMinor) {
        mutableStateOf(
            if ((progState?.retroRevenueMinor ?: 0L) > 0L) {
                MoneyCurrencyHelper.formatMinor(progState?.retroRevenueMinor ?: 0L, progState?.retroCurrencyCode ?: money.primaryCurrencyCode)
            } else "0"
        )
    }
    var retroLessons by remember(activeProg?.id) { mutableStateOf(progState?.retroLessonsLearned.orEmpty()) }
    var retroNext by remember(activeProg?.id) { mutableStateOf(progState?.retroNextDecision.orEmpty()) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item(key = "prog-selector") {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(MoneyPillarCurriculumCatalog.programmes, key = { it.id }) { p ->
                    CairnSelectChip(
                        label = p.title.substringBefore(" ("),
                        selected = p.id == activeProg?.id,
                        onClick = { viewModel.selectMoneyProgramme(p.id) }
                    )
                }
            }
        }

        if (activeProg == null) {
            item(key = "prog-unselected") {
                CairnCard {
                    Text(
                        text = "Choose a Pathway (Optional)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text
                    )
                    Text(
                        text = "No earning or wealth pathway is pre-selected. Pick the track that fits your actual goal, time budget, and starting point — or stay focused purely on personal literacy and your ledger.",
                        style = MaterialTheme.typography.bodySmall,
                        color = style.text2
                    )
                }
            }
        }

        if (activeProg != null) {
            item(key = "prog-header") {
                val ratio = if (activeProg.milestones.isNotEmpty()) doneIds.size.toFloat() / activeProg.milestones.size.toFloat() else 0f
                CairnCard {
                    Text(activeProg.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = style.text)
                    Text("${activeProg.durationLabel} · ${doneIds.size}/${activeProg.milestones.size} milestones", style = MaterialTheme.typography.labelSmall, color = style.text2)
                    Text(activeProg.summary, style = MaterialTheme.typography.bodySmall, color = style.text)
                    CairnProgressTrack(progress = ratio, categoryKey = "systems")
                    CairnSunkenBox {
                        Text(activeProg.honestOutcomeNote, style = MaterialTheme.typography.labelSmall, color = style.text2)
                    }
                    val targetKind = activeProg.recommendedModels.firstOrNull() ?: MoneyVentureModelKind.FREELANCING_SERVICES
                    CairnSecondaryButton(
                        onClick = {
                            viewModel.createMoneyVenture(
                                name = activeProg.title.substringBefore(" ("),
                                modelKind = targetKind,
                                currencyCode = money.primaryCurrencyCode,
                                problemStatement = activeProg.summary
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Create Venture from Path (Evaluating)") }
                }
            }

            items(activeProg.milestones, key = { "${activeProg.id}:${it.id}" }) { ms ->
                val done = ms.id in doneIds
                val savedNote = progState?.milestoneNotes?.get(ms.id).orEmpty()
                var noteDraft by remember(activeProg.id, ms.id, savedNote) { mutableStateOf(savedNote) }
                CairnCard {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${ms.code} · ${ms.title}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = style.text)
                            Text("${ms.windowLabel} · ~${ms.suggestedMinutes}m", style = MaterialTheme.typography.labelSmall, color = style.text2)
                        }
                        CairnSelectChip(
                            label = if (done) "Done" else "Check",
                            selected = done,
                            onClick = { viewModel.toggleMoneyProgrammeMilestone(activeProg.id, ms.id, noteDraft.takeIf { it.isNotBlank() }) }
                        )
                    }
                    Text(ms.objective, style = MaterialTheme.typography.bodySmall, color = style.text)
                    Text("Deliverable: ${ms.verifiableDeliverable}", style = MaterialTheme.typography.labelSmall, color = style.text2)
                    OutlinedTextField(
                        value = noteDraft,
                        onValueChange = { noteDraft = it },
                        label = { Text("Evidence / milestone note (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CairnSelectChip(
                            label = "Schedule ${ms.suggestedMinutes}m Block",
                            selected = false,
                            onClick = { viewModel.scheduleMoneyFocusBlock("${ms.code}: ${ms.title}", ms.suggestedMinutes, "${activeProg.id}:${ms.id}") }
                        )
                    }
                }
            }

            item(key = "prog-retro") {
                CairnCard {
                    Text(
                        if (activeProg.id == "prog_editing_90d") "M8 Honest 90-Day Retro (0 Clients Supported)" else "Programme Retro & Next Call",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = retroClients, onValueChange = { retroClients = it }, label = { Text("Clients won") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = retroRevenue, onValueChange = { retroRevenue = it }, label = { Text("Revenue (${money.primaryCurrencyCode})") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(value = retroLessons, onValueChange = { retroLessons = it }, label = { Text("What actually worked / failed?") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = retroNext, onValueChange = { retroNext = it }, label = { Text("Next decision (double down / pivot / pause)") }, modifier = Modifier.fillMaxWidth())
                    CairnPrimaryButton(
                        onClick = {
                            val revMinor = MoneyCurrencyHelper.parseToMinorUnits(retroRevenue, money.primaryCurrencyCode) ?: 0L
                            viewModel.saveMoneyProgrammeRetro(
                                programmeId = activeProg.id,
                                clientsWon = retroClients.toIntOrNull() ?: 0,
                                revenueMinor = revMinor,
                                currencyCode = money.primaryCurrencyCode,
                                lessonsLearned = retroLessons,
                                nextDecision = retroNext
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Save Honest Retro") }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun MoneyVenturesTab(money: MoneyPillarState, viewModel: SanctuaryViewModel) {
    val style = LocalSanctuaryStyle.current
    var newName by remember { mutableStateOf("") }
    var newModel by remember { mutableStateOf(MoneyVentureModelKind.FREELANCING_SERVICES) }
    var newWeeklyHours by remember { mutableStateOf("5") }
    var wipBlockDialog by remember { mutableStateOf<Pair<String, MoneyWipTransitionResult.BlockedByWipLimit>?>(null) }
    var overrideReason by remember { mutableStateOf("") }

    var offerTitle by remember { mutableStateOf("") }
    var offerPrice by remember { mutableStateOf("") }
    var offerDeliverables by remember { mutableStateOf("") }

    var leadName by remember { mutableStateOf("") }
    var leadChannel by remember { mutableStateOf("DM") }
    var leadFollowUp by remember { mutableStateOf("") }
    var leadEstValue by remember { mutableStateOf("") }

    var delClient by remember { mutableStateOf("") }
    var delTitle by remember { mutableStateOf("") }
    var delFee by remember { mutableStateOf("") }
    var delDeadline by remember { mutableStateOf("") }

    var pfTitle by remember { mutableStateOf("") }
    var pfKind by remember { mutableStateOf("sample") }
    var pfStack by remember { mutableStateOf("") }
    var pfOutcome by remember { mutableStateOf("") }

    var contentTitle by remember { mutableStateOf("") }
    var contentPlatform by remember { mutableStateOf("YouTube Shorts") }
    var contentHook by remember { mutableStateOf("") }
    var contentCta by remember { mutableStateOf("") }

    val activeVenture = money.ventures.firstOrNull { it.id == money.selectedVentureId } ?: money.ventures.firstOrNull()
    val activeCount = money.ventures.count { it.status.countsTowardWip }
    val activeWeeklyHours = remember(money.ventures) { MoneyPillarEngine.computeActiveWeeklyVentureHours(money) }

    var scoreProblem by remember(activeVenture?.id, activeVenture?.scorecard?.problemClarity) {
        mutableIntStateOf(activeVenture?.scorecard?.problemClarity ?: 3)
    }
    var scoreDemand by remember(activeVenture?.id, activeVenture?.scorecard?.demandEvidence) {
        mutableIntStateOf(activeVenture?.scorecard?.demandEvidence ?: 2)
    }
    var scoreFit by remember(activeVenture?.id, activeVenture?.scorecard?.skillFit) {
        mutableIntStateOf(activeVenture?.scorecard?.skillFit ?: 3)
    }
    var scoreTime by remember(activeVenture?.id, activeVenture?.scorecard?.timeFeasibility) {
        mutableIntStateOf(activeVenture?.scorecard?.timeFeasibility ?: 3)
    }
    var scoreRisk by remember(activeVenture?.id, activeVenture?.scorecard?.capitalRiskSafety) {
        mutableIntStateOf(activeVenture?.scorecard?.capitalRiskSafety ?: 4)
    }
    var scoreMargin by remember(activeVenture?.id, activeVenture?.scorecard?.marginPotential) {
        mutableIntStateOf(activeVenture?.scorecard?.marginPotential ?: 3)
    }
    var scoreEvidenceNote by remember(activeVenture?.id) { mutableStateOf(activeVenture?.scorecard?.evidenceNote.orEmpty()) }
    var scoreBiggestRisk by remember(activeVenture?.id) { mutableStateOf(activeVenture?.scorecard?.biggestRisk.orEmpty()) }
    var scoreNextTest by remember(activeVenture?.id) { mutableStateOf(activeVenture?.scorecard?.nextValidationTest.orEmpty()) }

    var opsWeeklyHours by remember(activeVenture?.id, activeVenture?.weeklyHoursBudget) {
        mutableStateOf((activeVenture?.weeklyHoursBudget ?: 5).toString())
    }
    var opsChannel by remember(activeVenture?.id) { mutableStateOf(activeVenture?.distributionChannel.orEmpty()) }
    var opsSop by remember(activeVenture?.id) { mutableStateOf(activeVenture?.systemsAndSopNote.orEmpty()) }
    var opsDelegation by remember(activeVenture?.id) { mutableStateOf(activeVenture?.delegationNote.orEmpty()) }

    wipBlockDialog?.let { (vId, blocked) ->
        AlertDialog(
            onDismissRequest = { wipBlockDialog = null; overrideReason = "" },
            title = { Text("Focus Guardrail (${blocked.activeCount}/${blocked.maxAllowed} Active)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Already active: ${blocked.activeVentureNames.joinToString(", ")}. Running too many active ventures early splits focus. Pause one first, or enter a deliberate override reason.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = overrideReason,
                        onValueChange = { overrideReason = it },
                        label = { Text("Override reason (optional)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = overrideReason.trim().isNotEmpty(),
                    onClick = {
                        viewModel.trySetMoneyVentureStatus(vId, MoneyVentureStatus.ACTIVE, overrideReason.trim())
                        wipBlockDialog = null
                        overrideReason = ""
                    }
                ) { Text("Override & Activate") }
            },
            dismissButton = {
                TextButton(onClick = { wipBlockDialog = null; overrideReason = "" }) { Text("Keep Evaluating") }
            }
        )
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item(key = "ven-wip-banner") {
            CairnSunkenBox {
                val capacityText = if (activeWeeklyHours > 35) {
                    "Active Ventures: $activeCount / ${money.maxActiveVentures} WIP · ${activeWeeklyHours}h/wk committed (overload warning: trim hours or pause a venture). Deleting always preserves Ledger history."
                } else {
                    "Active Ventures: $activeCount / ${money.maxActiveVentures} WIP · ${activeWeeklyHours}h/wk committed. Deleting a venture or delivery always preserves historical Ledger transactions."
                }
                Text(capacityText, style = MaterialTheme.typography.labelSmall, color = style.text2)
            }
        }

        if (money.ventures.size > 1) {
            item(key = "ven-switcher") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(money.ventures, key = { "sw-${it.id}" }) { v ->
                        CairnSelectChip(
                            label = "${v.name} (${v.status.label})",
                            selected = v.id == activeVenture?.id,
                            onClick = { viewModel.selectMoneyVenture(v.id) }
                        )
                    }
                }
            }
        }

        item(key = "ven-create") {
            CairnCard {
                Text("Add Venture / Opportunity", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = style.text)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = newName, onValueChange = { newName = it }, label = { Text("Venture name") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = newWeeklyHours, onValueChange = { newWeeklyHours = it }, label = { Text("Hrs/wk") }, singleLine = true, modifier = Modifier.weight(0.45f))
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(MoneyVentureModelKind.entries, key = { it.id }) { mk ->
                        CairnSelectChip(label = mk.label.substringBefore(" &"), selected = newModel == mk, onClick = { newModel = mk })
                    }
                }
                CairnPrimaryButton(
                    onClick = {
                        viewModel.createMoneyVenture(
                            name = newName,
                            modelKind = newModel,
                            currencyCode = money.primaryCurrencyCode,
                            weeklyHoursBudget = newWeeklyHours.toIntOrNull() ?: 5
                        )
                        newName = ""
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Add as Evaluating") }
            }
        }

        items(money.ventures, key = { it.id }) { v ->
            val validation = MoneyPillarEngine.evaluateOpportunityValidation(
                venture = v,
                allEvidence = money.opportunityEvidence,
                transactions = money.transactions,
                leads = money.leads,
                deliveries = money.deliveries,
                todayStr = com.selfcarehero.nativeapp.domain.DateTimeUtils.todayStr()
            )
            val isSelected = v.id == activeVenture?.id
            CairnCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(v.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = style.text)
                        Text("${v.modelKind.label} · ${v.status.label} · ${v.weeklyHoursBudget}h/wk · Self-rated ${validation.selfRatedScore}/100 · Stage: ${validation.stage.label}", style = MaterialTheme.typography.labelSmall, color = style.text2)
                    }
                    CairnSelectChip(
                        label = if (isSelected) "Selected" else "Inspect",
                        selected = isSelected,
                        onClick = { viewModel.selectMoneyVenture(v.id) }
                    )
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    MoneyVentureStatus.entries.forEach { st ->
                        CairnSelectChip(
                            label = st.label,
                            selected = v.status == st,
                            onClick = {
                                viewModel.trySetMoneyVentureStatus(v.id, st) { blocked ->
                                    wipBlockDialog = v.id to blocked
                                }
                            }
                        )
                    }
                    CairnSelectChip(label = "Remove", selected = false, onClick = { viewModel.deleteMoneyVenturePreservingLedger(v.id) })
                }
                Text("Validation: ${validation.recommendation}", style = MaterialTheme.typography.labelSmall, color = style.text2)
            }
        }

        if (activeVenture != null) {
            item(key = "ven-scorecard-ops") {
                CairnCard {
                    Text("Scorecard & Operations — ${activeVenture.name}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = style.text)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        CairnSelectChip(label = "Problem:$scoreProblem", selected = false, onClick = { scoreProblem = (scoreProblem % 5) + 1 })
                        CairnSelectChip(label = "Demand:$scoreDemand", selected = false, onClick = { scoreDemand = (scoreDemand % 5) + 1 })
                        CairnSelectChip(label = "Fit:$scoreFit", selected = false, onClick = { scoreFit = (scoreFit % 5) + 1 })
                        CairnSelectChip(label = "Time:$scoreTime", selected = false, onClick = { scoreTime = (scoreTime % 5) + 1 })
                        CairnSelectChip(label = "RiskSafe:$scoreRisk", selected = false, onClick = { scoreRisk = (scoreRisk % 5) + 1 })
                        CairnSelectChip(label = "Margin:$scoreMargin", selected = false, onClick = { scoreMargin = (scoreMargin % 5) + 1 })
                    }
                    OutlinedTextField(value = scoreEvidenceNote, onValueChange = { scoreEvidenceNote = it }, label = { Text("Legacy note (unverified — does not validate)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = scoreBiggestRisk, onValueChange = { scoreBiggestRisk = it }, label = { Text("Biggest risk") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = scoreNextTest, onValueChange = { scoreNextTest = it }, label = { Text("Next test") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    CairnSecondaryButton(
                        onClick = {
                            viewModel.updateMoneyVentureScorecard(
                                activeVenture.id,
                                MoneyOpportunityScorecard(
                                    problemClarity = scoreProblem,
                                    demandEvidence = scoreDemand,
                                    skillFit = scoreFit,
                                    timeFeasibility = scoreTime,
                                    capitalRiskSafety = scoreRisk,
                                    marginPotential = scoreMargin,
                                    evidenceNote = scoreEvidenceNote,
                                    biggestRisk = scoreBiggestRisk,
                                    nextValidationTest = scoreNextTest
                                )
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Save Score") }

                    CairnEditorialDivider(modifier = Modifier.padding(vertical = 4.dp))
                    Text("Systems, SOP & Weekly Capacity", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = style.text)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = opsWeeklyHours, onValueChange = { opsWeeklyHours = it }, label = { Text("Hrs/wk") }, singleLine = true, modifier = Modifier.weight(0.45f))
                        OutlinedTextField(value = opsChannel, onValueChange = { opsChannel = it }, label = { Text("Primary channel") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(value = opsSop, onValueChange = { opsSop = it }, label = { Text("Repeatable SOP / automation checklist") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = opsDelegation, onValueChange = { opsDelegation = it }, label = { Text("Delegation / bottleneck note") }, modifier = Modifier.fillMaxWidth())
                    CairnSecondaryButton(
                        onClick = {
                            viewModel.updateMoneyVentureOperations(
                                ventureId = activeVenture.id,
                                weeklyHoursBudget = opsWeeklyHours.toIntOrNull() ?: 5,
                                systemsAndSopNote = opsSop,
                                delegationNote = opsDelegation,
                                distributionChannel = opsChannel
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Save Operations Plan") }
                }
            }

            item(key = "ven-validation") {
                MoneyOpportunityValidationCard(
                    venture = activeVenture,
                    money = money,
                    viewModel = viewModel
                )
            }

            item(key = "ven-offers-leads") {
                CairnCard {
                    Text("Offers & Leads — ${activeVenture.name}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = style.text)
                    money.offers.filter { it.ventureId == activeVenture.id }.forEach { off ->
                        Text("${off.title} · ${MoneyCurrencyHelper.formatMinor(off.priceMinor, off.currencyCode, money.privacyMasked)} · ${off.turnaroundDays}d · ${off.revisionLimit} rev", style = MaterialTheme.typography.bodySmall, color = style.text)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = offerTitle, onValueChange = { offerTitle = it }, label = { Text("Offer title") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = offerPrice, onValueChange = { offerPrice = it }, label = { Text("Price") }, singleLine = true, modifier = Modifier.weight(0.6f))
                    }
                    OutlinedTextField(value = offerDeliverables, onValueChange = { offerDeliverables = it }, label = { Text("Deliverables scope") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    CairnSecondaryButton(
                        onClick = {
                            val p = MoneyCurrencyHelper.parseToMinorUnits(offerPrice, activeVenture.currencyCode) ?: 0L
                            viewModel.addMoneyOffer(activeVenture.id, offerTitle, offerDeliverables, 5, 2, p, activeVenture.currencyCode)
                            offerTitle = ""; offerPrice = ""; offerDeliverables = ""
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Add Offer") }

                    CairnEditorialDivider(modifier = Modifier.padding(vertical = 4.dp))
                    money.leads.filter { it.ventureId == activeVenture.id }.forEach { ld ->
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    "${ld.name} · ${ld.stage.label}${if (ld.estimatedValueMinor > 0L) " (${MoneyCurrencyHelper.formatMinor(ld.estimatedValueMinor, ld.currencyCode, money.privacyMasked)})" else ""}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = style.text,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                CairnSelectChip(
                                    label = "Advance",
                                    selected = false,
                                    onClick = {
                                        val entries = MoneyLeadStage.entries
                                        val next = entries.getOrNull((entries.indexOf(ld.stage) + 1) % entries.size) ?: MoneyLeadStage.CONTACTED
                                        viewModel.advanceMoneyLeadStage(ld.id, next)
                                    }
                                )
                                CairnSelectChip(
                                    label = "Won → Delivery",
                                    selected = false,
                                    onClick = { viewModel.convertMoneyWonLeadToDelivery(ld.id) }
                                )
                            }
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = leadName, onValueChange = { leadName = it }, label = { Text("Lead name") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = leadChannel, onValueChange = { leadChannel = it }, label = { Text("Channel") }, singleLine = true, modifier = Modifier.weight(0.6f))
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = leadEstValue, onValueChange = { leadEstValue = it }, label = { Text("Est. value") }, singleLine = true, modifier = Modifier.weight(0.8f))
                        OutlinedTextField(value = leadFollowUp, onValueChange = { leadFollowUp = it }, label = { Text("Follow-up YYYY-MM-DD") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    CairnSecondaryButton(
                        onClick = {
                            val estMinor = MoneyCurrencyHelper.parseToMinorUnits(leadEstValue, activeVenture.currencyCode) ?: 0L
                            viewModel.addMoneyLead(activeVenture.id, leadName, leadChannel, leadFollowUp, estMinor, activeVenture.currencyCode)
                            leadName = ""; leadEstValue = ""; leadFollowUp = ""
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Add Lead") }
                }
            }

            item(key = "ven-delivery-portfolio") {
                CairnCard {
                    Text("Client Deliveries (${money.deliveries.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = style.text)
                    money.deliveries.filter { it.ventureId == activeVenture.id }.forEach { d ->
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                "${d.clientName} — ${d.projectTitle} (${d.status.label})${if (d.agreedFeeMinor > 0L) " · ${MoneyCurrencyHelper.formatMinor(d.agreedFeeMinor, d.currencyCode, money.privacyMasked)}" else ""}",
                                style = MaterialTheme.typography.bodySmall,
                                color = style.text
                            )
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(MoneyDeliveryStatus.IN_PROGRESS, MoneyDeliveryStatus.DELIVERED, MoneyDeliveryStatus.COMPLETED).forEach { st ->
                                    CairnSelectChip(label = st.label, selected = d.status == st, onClick = { viewModel.updateMoneyDeliveryStatus(d.id, st) })
                                }
                                if (d.agreedFeeMinor > 0L) {
                                    CairnSelectChip(label = "Log Invoiced", selected = false, onClick = { viewModel.logMoneyDeliveryToLedger(d.id, MoneyTxStatus.INVOICED) })
                                    CairnSelectChip(label = "Log Paid", selected = false, onClick = { viewModel.logMoneyDeliveryToLedger(d.id, MoneyTxStatus.RECEIVED) })
                                }
                                CairnSelectChip(label = "Schedule Block", selected = false, onClick = { viewModel.scheduleMoneyFocusBlock("${d.clientName}: ${d.projectTitle}", 60, d.id) })
                                CairnSelectChip(label = "Delete (Keep Ledger)", selected = false, onClick = { viewModel.deleteMoneyDeliveryPreservingLedger(d.id) })
                            }
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = delClient, onValueChange = { delClient = it }, label = { Text("Client") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = delFee, onValueChange = { delFee = it }, label = { Text("Fee") }, singleLine = true, modifier = Modifier.weight(0.6f))
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = delTitle, onValueChange = { delTitle = it }, label = { Text("Project title") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = delDeadline, onValueChange = { delDeadline = it }, label = { Text("Due YYYY-MM-DD") }, singleLine = true, modifier = Modifier.weight(0.8f))
                    }
                    CairnSecondaryButton(
                        onClick = {
                            val fee = MoneyCurrencyHelper.parseToMinorUnits(delFee, activeVenture.currencyCode) ?: 0L
                            viewModel.addMoneyClientDelivery(activeVenture.id, delClient, delTitle, fee, activeVenture.currencyCode, delDeadline)
                            delClient = ""; delTitle = ""; delFee = ""; delDeadline = ""
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Add Delivery") }

                    CairnEditorialDivider(modifier = Modifier.padding(vertical = 4.dp))
                    Text("Portfolio Proof (${money.portfolioItems.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = style.text)
                    money.portfolioItems.forEach { pf ->
                        Text(
                            "• ${pf.title} (${pf.kind})${if (pf.formatOrStack.isNotBlank()) " · ${pf.formatOrStack}" else ""}${if (pf.outcomeNote.isNotBlank()) " — ${pf.outcomeNote}" else ""}",
                            style = MaterialTheme.typography.bodySmall,
                            color = style.text
                        )
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("sample", "case_study", "prototype", "template").forEach { k ->
                            CairnSelectChip(label = k.replace("_", " "), selected = pfKind == k, onClick = { pfKind = k })
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = pfTitle, onValueChange = { pfTitle = it }, label = { Text("Sample / case study title") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = pfStack, onValueChange = { pfStack = it }, label = { Text("Format / stack") }, singleLine = true, modifier = Modifier.weight(0.75f))
                    }
                    OutlinedTextField(value = pfOutcome, onValueChange = { pfOutcome = it }, label = { Text("Outcome / proof note") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    CairnSecondaryButton(
                        onClick = {
                            viewModel.addMoneyPortfolioItem(activeVenture.id, pfTitle, pfKind, pfStack, "", pfOutcome)
                            pfTitle = ""; pfStack = ""; pfOutcome = ""
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Add Portfolio Proof") }
                }
            }
        }

        item(key = "ven-content-pipeline") {
            CairnCard {
                Text("Content Asset Pipeline (${money.contentItems.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = style.text)
                money.contentItems.forEach { c ->
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("${c.title} · ${c.platform} (${c.stage.label})", style = MaterialTheme.typography.bodySmall, color = style.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (c.hookOrAngle.isNotBlank() || c.ctaGoal.isNotBlank()) {
                            Text("${c.hookOrAngle}${if (c.ctaGoal.isNotBlank()) " · CTA: ${c.ctaGoal}" else ""}", style = MaterialTheme.typography.labelSmall, color = style.text2)
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            CairnSelectChip(
                                label = "Next Stage",
                                selected = false,
                                onClick = {
                                    val all = MoneyContentStage.entries
                                    val next = all.getOrNull((all.indexOf(c.stage) + 1) % all.size) ?: MoneyContentStage.PUBLISHED
                                    viewModel.updateMoneyContentStage(c.id, next)
                                }
                            )
                            CairnSelectChip(
                                label = "Schedule Block",
                                selected = false,
                                onClick = { viewModel.scheduleMoneyFocusBlock("Content: ${c.title}", 45, c.id) }
                            )
                        }
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = contentTitle, onValueChange = { contentTitle = it }, label = { Text("Content idea") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = contentPlatform, onValueChange = { contentPlatform = it }, label = { Text("Platform") }, singleLine = true, modifier = Modifier.weight(0.7f))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = contentHook, onValueChange = { contentHook = it }, label = { Text("Hook / angle") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = contentCta, onValueChange = { contentCta = it }, label = { Text("CTA goal") }, singleLine = true, modifier = Modifier.weight(0.7f))
                }
                CairnSecondaryButton(
                    onClick = {
                        viewModel.addMoneyContentItem(activeVenture?.id, contentTitle, contentPlatform, contentHook, contentCta)
                        contentTitle = ""; contentHook = ""; contentCta = ""
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Add to Content Pipeline") }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun MoneyPlanAndToolsTab(
    money: MoneyPillarState,
    today: String,
    viewModel: SanctuaryViewModel
) {
    val style = LocalSanctuaryStyle.current
    val curr = money.primaryCurrencyCode
    val self = money.selfAssessment

    var awarenessLvl by remember(self.awarenessLevel) { mutableIntStateOf(self.awarenessLevel) }
    var budgetingLvl by remember(self.budgetingConfidence) { mutableIntStateOf(self.budgetingConfidence) }
    var earningLvl by remember(self.earningClarity) { mutableIntStateOf(self.earningClarity) }
    var riskLvl by remember(self.riskAwareness) { mutableIntStateOf(self.riskAwareness) }
    var runwayMonths by remember(self.emergencyRunwayTargetMonths) { mutableIntStateOf(self.emergencyRunwayTargetMonths) }
    var targetSavingsPct by remember(self.targetSavingsRatePercent) { mutableIntStateOf(self.targetSavingsRatePercent) }
    var mindsetNote by remember(self.moneyMindsetNote) { mutableStateOf(self.moneyMindsetNote) }
    var essBurnStr by remember(self.monthlyEssentialExpenseMinor) {
        mutableStateOf(if (self.monthlyEssentialExpenseMinor > 0L) (self.monthlyEssentialExpenseMinor / MoneyCurrencyHelper.minorFactor(curr)).toString() else "")
    }

    var uePrice by remember { mutableStateOf("") }
    var ueVar by remember { mutableStateOf("") }
    var ueFixed by remember { mutableStateOf("") }
    var ueMkt by remember { mutableStateOf("") }
    var ueCust by remember { mutableStateOf("5") }
    var ueLife by remember { mutableStateOf("6") }

    var fcStart by remember { mutableStateOf("") }
    var fcInc by remember { mutableStateOf("") }
    var fcExp by remember { mutableStateOf("") }

    var fxFrom by remember { mutableStateOf("USD") }
    var fxRate by remember { mutableStateOf("") }

    var msTitle by remember { mutableStateOf("") }
    var msTarget by remember { mutableStateOf("") }
    var msCategory by remember { mutableStateOf("resilience") }

    val ueResult = remember(money.unitEconomicsInputs) { MoneyPillarEngine.computeUnitEconomics(money.unitEconomicsInputs) }
    val fcRows = remember(money.forecastInputs) { MoneyPillarEngine.computeForecast(money.forecastInputs) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item(key = "tools-disclaimer") {
            CairnSunkenBox { Text(MONEY_NON_ADVISORY_NOTICE, style = MaterialTheme.typography.labelSmall, color = style.text2) }
        }

        item(key = "tools-self-assessment") {
            CairnCard {
                Text("Financial Baseline, Self-Understanding & Runway", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = style.text)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    CairnSelectChip(label = "Awareness:$awarenessLvl/5", selected = false, onClick = { awarenessLvl = (awarenessLvl % 5) + 1 })
                    CairnSelectChip(label = "Budgeting:$budgetingLvl/5", selected = false, onClick = { budgetingLvl = (budgetingLvl % 5) + 1 })
                    CairnSelectChip(label = "Earning:$earningLvl/5", selected = false, onClick = { earningLvl = (earningLvl % 5) + 1 })
                    CairnSelectChip(label = "RiskSafe:$riskLvl/5", selected = false, onClick = { riskLvl = (riskLvl % 5) + 1 })
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(3, 6, 9, 12).forEach { mo ->
                        CairnSelectChip(label = "Runway ${mo}mo", selected = runwayMonths == mo, onClick = { runwayMonths = mo })
                    }
                    listOf(10, 20, 30, 50).forEach { pct ->
                        CairnSelectChip(label = "Save $pct%", selected = targetSavingsPct == pct, onClick = { targetSavingsPct = pct })
                    }
                }
                OutlinedTextField(value = essBurnStr, onValueChange = { essBurnStr = it }, label = { Text("Monthly essential expenses ($curr)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = mindsetNote, onValueChange = { mindsetNote = it }, label = { Text("Personal money boundary / mindset rule") }, modifier = Modifier.fillMaxWidth())
                CairnSecondaryButton(
                    onClick = {
                        val minor = MoneyCurrencyHelper.parseToMinorUnits(essBurnStr, curr) ?: 0L
                        viewModel.saveMoneySelfAssessment(
                            self.copy(
                                awarenessLevel = awarenessLvl,
                                budgetingConfidence = budgetingLvl,
                                earningClarity = earningLvl,
                                riskAwareness = riskLvl,
                                emergencyRunwayTargetMonths = runwayMonths,
                                targetSavingsRatePercent = targetSavingsPct,
                                monthlyEssentialExpenseMinor = minor.coerceAtLeast(0L),
                                currencyCode = curr,
                                moneyMindsetNote = mindsetNote.trim()
                            )
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Save Essential Burn Baseline") }
            }
        }

        item(key = "tools-unit-econ") {
            CairnCard {
                Text("Unit Economics Calculator", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = style.text)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = uePrice, onValueChange = { uePrice = it }, label = { Text("Price") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = ueVar, onValueChange = { ueVar = it }, label = { Text("Var Cost") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = ueFixed, onValueChange = { ueFixed = it }, label = { Text("Fixed/mo") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = ueMkt, onValueChange = { ueMkt = it }, label = { Text("Mktg/mo") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = ueCust, onValueChange = { ueCust = it }, label = { Text("New Cust/mo") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = ueLife, onValueChange = { ueLife = it }, label = { Text("Life (mo)") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                CairnPrimaryButton(
                    onClick = {
                        viewModel.updateMoneyUnitEconomicsInputs(
                            MoneyUnitEconomicsInputs(
                                currencyCode = curr,
                                priceMinor = MoneyCurrencyHelper.parseToMinorUnits(uePrice, curr) ?: 0L,
                                variableCostMinor = MoneyCurrencyHelper.parseToMinorUnits(ueVar, curr) ?: 0L,
                                monthlyFixedCostMinor = MoneyCurrencyHelper.parseToMinorUnits(ueFixed, curr) ?: 0L,
                                monthlyMarketingSpendMinor = MoneyCurrencyHelper.parseToMinorUnits(ueMkt, curr) ?: 0L,
                                newCustomersPerMonth = ueCust.toIntOrNull() ?: 0,
                                avgCustomerLifespanMonths = (ueLife.toIntOrNull() ?: 1).coerceAtLeast(1)
                            )
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Calculate Unit Economics") }
                CairnSunkenBox {
                    Text("Contribution Margin: ${MoneyCurrencyHelper.formatMinor(ueResult.contributionMarginMinor, money.unitEconomicsInputs.currencyCode)} (${ueResult.grossMarginPercent?.let { String.format(Locale.US, "%.1f%%", it) } ?: "—"})", style = MaterialTheme.typography.bodySmall, color = style.text)
                    Text("Break-Even: ${ueResult.breakEvenUnits?.let { String.format(Locale.US, "%.1f units", it) } ?: "—"} · CAC: ${ueResult.cacMinor?.let { MoneyCurrencyHelper.formatMinor(it, money.unitEconomicsInputs.currencyCode) } ?: "—"} · LTV:CAC: ${ueResult.ltvToCacRatio?.let { String.format(Locale.US, "%.2fx", it) } ?: "—"}", style = MaterialTheme.typography.labelSmall, color = style.text2)
                    Text(ueResult.note, style = MaterialTheme.typography.labelSmall, color = style.text2)
                }
            }
        }

        item(key = "tools-forecast") {
            CairnCard {
                Text("Illustrative Cash Scenario Forecaster (12 mo)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = style.text)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = fcStart, onValueChange = { fcStart = it }, label = { Text("Start Cash") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = fcInc, onValueChange = { fcInc = it }, label = { Text("Income/mo") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = fcExp, onValueChange = { fcExp = it }, label = { Text("Exp/mo") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                CairnSecondaryButton(
                    onClick = {
                        viewModel.updateMoneyForecastInputs(
                            MoneyForecastInputs(
                                currencyCode = curr,
                                startingCashMinor = MoneyCurrencyHelper.parseToMinorUnits(fcStart, curr) ?: 0L,
                                monthlyIncomeMinor = MoneyCurrencyHelper.parseToMinorUnits(fcInc, curr) ?: 0L,
                                monthlyExpenseMinor = MoneyCurrencyHelper.parseToMinorUnits(fcExp, curr) ?: 0L
                            )
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Run Scenario Math") }
                listOf(3, 6, 12).forEach { m ->
                    fcRows.firstOrNull { it.monthIndex == m }?.let { row ->
                        Text(
                            "Month $m: Cons ${MoneyCurrencyHelper.formatMinor(row.conservativeCashMinor, money.forecastInputs.currencyCode, money.privacyMasked)} · Base ${MoneyCurrencyHelper.formatMinor(row.baseCashMinor, money.forecastInputs.currencyCode, money.privacyMasked)} · Stretch ${MoneyCurrencyHelper.formatMinor(row.stretchCashMinor, money.forecastInputs.currencyCode, money.privacyMasked)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = style.text2
                        )
                    }
                }
            }
        }

        item(key = "tools-milestones") {
            CairnCard {
                Text("Milestones & Roadmap Links (${money.milestones.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = style.text)
                money.milestones.forEach { ms ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("${if (ms.achieved) "✓ " else ""}${ms.title} (${ms.category})", style = MaterialTheme.typography.bodySmall, color = style.text, modifier = Modifier.weight(1f))
                        CairnSelectChip(label = if (ms.achieved) "Done" else "Mark", selected = ms.achieved, onClick = { viewModel.toggleMoneyMilestoneAchieved(ms.id) })
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("resilience", "income", "venture", "wealth", "learning").forEach { cat ->
                        CairnSelectChip(label = cat.replaceFirstChar { it.uppercase() }, selected = msCategory == cat, onClick = { msCategory = cat })
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = msTitle, onValueChange = { msTitle = it }, label = { Text("Milestone title") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = msTarget, onValueChange = { msTarget = it }, label = { Text("Target") }, singleLine = true, modifier = Modifier.weight(0.6f))
                }
                CairnSecondaryButton(
                    onClick = {
                        val amt = MoneyCurrencyHelper.parseToMinorUnits(msTarget, curr)
                        viewModel.addMoneyMilestone(msTitle, msCategory, amt, curr, "", createRoadmapGoal = true)
                        msTitle = ""; msTarget = ""
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Add Milestone & Link to Roadmap") }
            }
        }

        item(key = "tools-fx") {
            CairnCard {
                Text("Optional Display-Only FX Rates (Dated, User-Entered)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = style.text)
                money.optInFxRates.take(4).forEach { r ->
                    Text("1 ${r.fromCurrency} ≈ ${r.rate} ${r.toCurrency} (user rate, ${r.asOfDate})", style = MaterialTheme.typography.labelSmall, color = style.text2)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = fxFrom, onValueChange = { fxFrom = it.uppercase().take(3) }, label = { Text("From") }, singleLine = true, modifier = Modifier.weight(0.5f))
                    OutlinedTextField(value = fxRate, onValueChange = { fxRate = it }, label = { Text("Rate to $curr") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                CairnSecondaryButton(
                    onClick = {
                        val parsed = fxRate.toDoubleOrNull() ?: 0.0
                        viewModel.saveMoneyFxReferenceRate(fxFrom, curr, parsed, today)
                        fxRate = ""
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Save Dated Reference Rate") }
            }
        }

        item(key = "tools-biases") {
            CairnCard {
                Text("Behavioural Bias Audit (${money.selfAssessment.checkedBiases.size}/${MoneyPillarCurriculumCatalog.biasChecklist.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = style.text)
                MoneyPillarCurriculumCatalog.biasChecklist.forEach { b ->
                    val checked = b.id in money.selfAssessment.checkedBiases
                    CairnSunkenBox(contentPadding = PaddingValues(10.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(b.label, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = style.text)
                                Text("Sign: ${b.warningSign}", style = MaterialTheme.typography.labelSmall, color = style.text2)
                                Text("Ask: ${b.counterQuestion}", style = MaterialTheme.typography.labelSmall, color = style.text)
                            }
                            CairnSelectChip(label = if (checked) "Audited" else b.label, selected = checked, onClick = { viewModel.toggleMoneyBiasCheck(b.id) })
                        }
                    }
                }
            }
        }
    }
}
