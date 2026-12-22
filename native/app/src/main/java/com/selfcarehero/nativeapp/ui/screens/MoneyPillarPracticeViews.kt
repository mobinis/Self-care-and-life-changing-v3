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
import com.selfcarehero.nativeapp.ui.createMoneyVenture
import com.selfcarehero.nativeapp.ui.deleteMoneyDeliveryPreservingLedger
import com.selfcarehero.nativeapp.ui.deleteMoneyVenturePreservingLedger
import com.selfcarehero.nativeapp.ui.saveMoneyFxReferenceRate
import com.selfcarehero.nativeapp.ui.saveMoneyProgrammeRetro
import com.selfcarehero.nativeapp.ui.saveMoneySelfAssessment
import com.selfcarehero.nativeapp.ui.scheduleMoneyFocusBlock
import com.selfcarehero.nativeapp.ui.selectMoneyProgramme
import com.selfcarehero.nativeapp.ui.toggleMoneyBiasCheck
import com.selfcarehero.nativeapp.ui.toggleMoneyMilestoneAchieved
import com.selfcarehero.nativeapp.ui.toggleMoneyProgrammeMilestone
import com.selfcarehero.nativeapp.ui.trySetMoneyVentureStatus
import com.selfcarehero.nativeapp.ui.updateMoneyContentStage
import com.selfcarehero.nativeapp.ui.updateMoneyDeliveryStatus
import com.selfcarehero.nativeapp.ui.updateMoneyForecastInputs
import com.selfcarehero.nativeapp.ui.updateMoneyUnitEconomicsInputs
import com.selfcarehero.nativeapp.ui.updateMoneyVentureScorecard
import com.selfcarehero.nativeapp.ui.theme.LocalSanctuaryStyle
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun MoneyModelsTab(money: MoneyPillarState, viewModel: SanctuaryViewModel) {
    val style = LocalSanctuaryStyle.current
    val pal = style.categoryPalette("systems")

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
        items(MoneyPillarCurriculumCatalog.businessModelPlaybooks, key = { it.kind.id }) { pb ->
            CairnCard(borderColor = pal.border) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(pb.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = style.text, modifier = Modifier.weight(1f))
                    CairnTagBadge(text = pb.capitalProfile, tint = pal.ink, background = pal.soft, border = pal.border)
                }
                Text(pb.tagline, style = MaterialTheme.typography.bodySmall, color = style.text)
                Text("Signal timeline: ${pb.timeToFirstSignal}", style = MaterialTheme.typography.labelSmall, color = style.text2)
                Text("Validation: ${pb.validationSteps.joinToString(" · ")}", style = MaterialTheme.typography.labelSmall, color = style.text)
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
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun MoneyProgramsTab(money: MoneyPillarState, viewModel: SanctuaryViewModel) {
    val style = LocalSanctuaryStyle.current
    val activeProg = MoneyPillarCurriculumCatalog.programmeById(money.activePathwayId)
        ?: MoneyPillarCurriculumCatalog.programmes.firstOrNull()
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
                }
            }

            items(activeProg.milestones, key = { "${activeProg.id}:${it.id}" }) { ms ->
                val done = ms.id in doneIds
                CairnCard {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${ms.code} · ${ms.title}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = style.text)
                            Text("${ms.windowLabel} · ~${ms.suggestedMinutes}m", style = MaterialTheme.typography.labelSmall, color = style.text2)
                        }
                        CairnSelectChip(
                            label = if (done) "Done" else "Check",
                            selected = done,
                            onClick = { viewModel.toggleMoneyProgrammeMilestone(activeProg.id, ms.id) }
                        )
                    }
                    Text(ms.objective, style = MaterialTheme.typography.bodySmall, color = style.text)
                    Text("Deliverable: ${ms.verifiableDeliverable}", style = MaterialTheme.typography.labelSmall, color = style.text2)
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
    var wipBlockDialog by remember { mutableStateOf<Pair<String, MoneyWipTransitionResult.BlockedByWipLimit>?>(null) }
    var overrideReason by remember { mutableStateOf("") }

    var offerTitle by remember { mutableStateOf("") }
    var offerPrice by remember { mutableStateOf("") }
    var offerDeliverables by remember { mutableStateOf("") }

    var leadName by remember { mutableStateOf("") }
    var leadChannel by remember { mutableStateOf("DM") }

    var delClient by remember { mutableStateOf("") }
    var delTitle by remember { mutableStateOf("") }
    var delFee by remember { mutableStateOf("") }

    var pfTitle by remember { mutableStateOf("") }
    var contentTitle by remember { mutableStateOf("") }
    var contentPlatform by remember { mutableStateOf("YouTube Shorts") }

    var scoreDemand by remember { mutableIntStateOf(2) }
    var scoreFit by remember { mutableIntStateOf(3) }
    var scoreRisk by remember { mutableIntStateOf(4) }

    val activeVenture = money.ventures.firstOrNull { it.id == money.selectedVentureId } ?: money.ventures.firstOrNull()
    val activeCount = money.ventures.count { it.status.countsTowardWip }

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
                Text(
                    "Active Ventures: $activeCount / ${money.maxActiveVentures} WIP limit. Deleting a venture or delivery always preserves historical Ledger transactions.",
                    style = MaterialTheme.typography.labelSmall,
                    color = style.text2
                )
            }
        }

        item(key = "ven-create") {
            CairnCard {
                Text("Add Venture / Opportunity", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = style.text)
                OutlinedTextField(value = newName, onValueChange = { newName = it }, label = { Text("Venture name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(MoneyVentureModelKind.entries, key = { it.id }) { mk ->
                        CairnSelectChip(label = mk.label.substringBefore(" &"), selected = newModel == mk, onClick = { newModel = mk })
                    }
                }
                CairnPrimaryButton(
                    onClick = {
                        viewModel.createMoneyVenture(newName, newModel, money.primaryCurrencyCode)
                        newName = ""
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Add as Evaluating") }
            }
        }

        items(money.ventures, key = { it.id }) { v ->
            val score = MoneyPillarEngine.scoreOpportunity(v.scorecard)
            CairnCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(v.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = style.text)
                        Text("${v.modelKind.label} · ${v.status.label} · Score ${score.totalScore}/100 (${score.tierLabel})", style = MaterialTheme.typography.labelSmall, color = style.text2)
                    }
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
                }
                Text("Scorecard note: ${score.recommendation}", style = MaterialTheme.typography.labelSmall, color = style.text2)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    CairnSelectChip(label = "Demand:$scoreDemand", selected = false, onClick = { scoreDemand = (scoreDemand % 5) + 1 })
                    CairnSelectChip(label = "Fit:$scoreFit", selected = false, onClick = { scoreFit = (scoreFit % 5) + 1 })
                    CairnSelectChip(label = "RiskSafe:$scoreRisk", selected = false, onClick = { scoreRisk = (scoreRisk % 5) + 1 })
                    CairnSelectChip(
                        label = "Save Score",
                        selected = false,
                        onClick = {
                            viewModel.updateMoneyVentureScorecard(
                                v.id,
                                MoneyOpportunityScorecard(demandEvidence = scoreDemand, skillFit = scoreFit, capitalRiskSafety = scoreRisk)
                            )
                        }
                    )
                    CairnSelectChip(label = "Remove", selected = false, onClick = { viewModel.deleteMoneyVenturePreservingLedger(v.id) })
                }
            }
        }

        if (activeVenture != null) {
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
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("${ld.name} · ${ld.stage.label}", style = MaterialTheme.typography.bodySmall, color = style.text, modifier = Modifier.weight(1f))
                            CairnSelectChip(
                                label = "Advance",
                                selected = false,
                                onClick = {
                                    val entries = MoneyLeadStage.entries
                                    val next = entries.getOrNull((entries.indexOf(ld.stage) + 1) % entries.size) ?: MoneyLeadStage.CONTACTED
                                    viewModel.advanceMoneyLeadStage(ld.id, next)
                                }
                            )
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = leadName, onValueChange = { leadName = it }, label = { Text("Lead name") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = leadChannel, onValueChange = { leadChannel = it }, label = { Text("Channel") }, singleLine = true, modifier = Modifier.weight(0.6f))
                    }
                    CairnSecondaryButton(
                        onClick = {
                            viewModel.addMoneyLead(activeVenture.id, leadName, leadChannel, "", 0L, activeVenture.currencyCode)
                            leadName = ""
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
                            Text("${d.clientName} — ${d.projectTitle} (${d.status.label})", style = MaterialTheme.typography.bodySmall, color = style.text)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(MoneyDeliveryStatus.IN_PROGRESS, MoneyDeliveryStatus.DELIVERED, MoneyDeliveryStatus.COMPLETED).forEach { st ->
                                    CairnSelectChip(label = st.label, selected = d.status == st, onClick = { viewModel.updateMoneyDeliveryStatus(d.id, st) })
                                }
                                CairnSelectChip(label = "Delete (Keep Ledger)", selected = false, onClick = { viewModel.deleteMoneyDeliveryPreservingLedger(d.id) })
                            }
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = delClient, onValueChange = { delClient = it }, label = { Text("Client") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = delFee, onValueChange = { delFee = it }, label = { Text("Fee") }, singleLine = true, modifier = Modifier.weight(0.6f))
                    }
                    OutlinedTextField(value = delTitle, onValueChange = { delTitle = it }, label = { Text("Project title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    CairnSecondaryButton(
                        onClick = {
                            val fee = MoneyCurrencyHelper.parseToMinorUnits(delFee, activeVenture.currencyCode) ?: 0L
                            viewModel.addMoneyClientDelivery(activeVenture.id, delClient, delTitle, fee, activeVenture.currencyCode, "")
                            delClient = ""; delTitle = ""; delFee = ""
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Add Delivery") }

                    CairnEditorialDivider(modifier = Modifier.padding(vertical = 4.dp))
                    Text("Portfolio Proof (${money.portfolioItems.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = style.text)
                    money.portfolioItems.forEach { pf ->
                        Text("• ${pf.title} (${pf.kind})", style = MaterialTheme.typography.bodySmall, color = style.text)
                    }
                    OutlinedTextField(value = pfTitle, onValueChange = { pfTitle = it }, label = { Text("New sample / case study title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    CairnSecondaryButton(
                        onClick = { viewModel.addMoneyPortfolioItem(activeVenture.id, pfTitle, "sample", ""); pfTitle = "" },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Add Portfolio Proof") }
                }
            }
        }

        item(key = "ven-content-pipeline") {
            CairnCard {
                Text("Content Asset Pipeline (${money.contentItems.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = style.text)
                money.contentItems.forEach { c ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("${c.title} · ${c.platform} (${c.stage.label})", style = MaterialTheme.typography.bodySmall, color = style.text, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        CairnSelectChip(
                            label = "Next Stage",
                            selected = false,
                            onClick = {
                                val all = MoneyContentStage.entries
                                val next = all.getOrNull((all.indexOf(c.stage) + 1) % all.size) ?: MoneyContentStage.PUBLISHED
                                viewModel.updateMoneyContentStage(c.id, next)
                            }
                        )
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = contentTitle, onValueChange = { contentTitle = it }, label = { Text("Content idea") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = contentPlatform, onValueChange = { contentPlatform = it }, label = { Text("Platform") }, singleLine = true, modifier = Modifier.weight(0.7f))
                }
                CairnSecondaryButton(
                    onClick = { viewModel.addMoneyContentItem(activeVenture?.id, contentTitle, contentPlatform, ""); contentTitle = "" },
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

    var essBurnStr by remember(money.selfAssessment.monthlyEssentialExpenseMinor) {
        mutableStateOf(if (money.selfAssessment.monthlyEssentialExpenseMinor > 0L) (money.selfAssessment.monthlyEssentialExpenseMinor / MoneyCurrencyHelper.minorFactor(curr)).toString() else "")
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
                Text("Financial Baseline & Runway", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = style.text)
                OutlinedTextField(value = essBurnStr, onValueChange = { essBurnStr = it }, label = { Text("Monthly essential expenses ($curr)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                CairnSecondaryButton(
                    onClick = {
                        val minor = MoneyCurrencyHelper.parseToMinorUnits(essBurnStr, curr) ?: 0L
                        viewModel.saveMoneySelfAssessment(money.selfAssessment.copy(monthlyEssentialExpenseMinor = minor.coerceAtLeast(0L), currencyCode = curr))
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
                        Text("${if (ms.achieved) "✓ " else ""}${ms.title}", style = MaterialTheme.typography.bodySmall, color = style.text, modifier = Modifier.weight(1f))
                        CairnSelectChip(label = if (ms.achieved) "Done" else "Mark", selected = ms.achieved, onClick = { viewModel.toggleMoneyMilestoneAchieved(ms.id) })
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = msTitle, onValueChange = { msTitle = it }, label = { Text("Milestone title") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = msTarget, onValueChange = { msTarget = it }, label = { Text("Target") }, singleLine = true, modifier = Modifier.weight(0.6f))
                }
                CairnSecondaryButton(
                    onClick = {
                        val amt = MoneyCurrencyHelper.parseToMinorUnits(msTarget, curr)
                        viewModel.addMoneyMilestone(msTitle, "resilience", amt, curr, "", createRoadmapGoal = true)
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
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    MoneyPillarCurriculumCatalog.biasChecklist.forEach { b ->
                        val checked = b.id in money.selfAssessment.checkedBiases
                        CairnSelectChip(label = b.label, selected = checked, onClick = { viewModel.toggleMoneyBiasCheck(b.id) })
                    }
                }
            }
        }
    }
}
