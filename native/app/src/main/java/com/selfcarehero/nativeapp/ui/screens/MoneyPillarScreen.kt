package com.selfcarehero.nativeapp.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.DateTimeUtils
import com.selfcarehero.nativeapp.domain.MONEY_NON_ADVISORY_NOTICE
import com.selfcarehero.nativeapp.domain.MoneyAccountKind
import com.selfcarehero.nativeapp.domain.MoneyCompetencyStage
import com.selfcarehero.nativeapp.domain.MoneyCurrencyHelper
import com.selfcarehero.nativeapp.domain.MoneyExerciseKind
import com.selfcarehero.nativeapp.domain.MoneyFinanceScope
import com.selfcarehero.nativeapp.domain.MoneyPillarCurriculumCatalog
import com.selfcarehero.nativeapp.domain.MoneyPillarEngine
import com.selfcarehero.nativeapp.domain.MoneyPillarState
import com.selfcarehero.nativeapp.domain.MoneyTxDirection
import com.selfcarehero.nativeapp.domain.MoneyTxStatus
import com.selfcarehero.nativeapp.ui.SanctuaryViewModel
import com.selfcarehero.nativeapp.ui.addMoneyAccount
import com.selfcarehero.nativeapp.ui.addMoneyBudgetCap
import com.selfcarehero.nativeapp.ui.addMoneyCommitment
import com.selfcarehero.nativeapp.ui.addMoneyTransaction
import com.selfcarehero.nativeapp.ui.archiveMoneyAccount
import com.selfcarehero.nativeapp.ui.components.CairnCard
import com.selfcarehero.nativeapp.ui.components.CairnEditorialDivider
import com.selfcarehero.nativeapp.ui.components.CairnIcons
import com.selfcarehero.nativeapp.ui.components.CairnPrimaryButton
import com.selfcarehero.nativeapp.ui.components.CairnProgressTrack
import com.selfcarehero.nativeapp.ui.components.CairnSecondaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSectionTitle
import com.selfcarehero.nativeapp.ui.components.CairnSelectChip
import com.selfcarehero.nativeapp.ui.components.CairnStatPill
import com.selfcarehero.nativeapp.ui.components.CairnSunkenBox
import com.selfcarehero.nativeapp.ui.components.CairnTagBadge
import com.selfcarehero.nativeapp.ui.components.CategoryIconTile
import com.selfcarehero.nativeapp.ui.components.CategoryTileSize
import com.selfcarehero.nativeapp.ui.deactivateMoneyCommitment
import com.selfcarehero.nativeapp.ui.deleteMoneyBudgetCap
import com.selfcarehero.nativeapp.ui.deleteMoneyTransaction
import com.selfcarehero.nativeapp.ui.logMoneyCommitmentNow
import com.selfcarehero.nativeapp.ui.openMoneyPillar
import com.selfcarehero.nativeapp.ui.saveMoneyLessonToRecall
import com.selfcarehero.nativeapp.ui.selectMoneyTab
import com.selfcarehero.nativeapp.ui.selectMoneyTrackAndLesson
import com.selfcarehero.nativeapp.ui.setMoneyPrimaryCurrency
import com.selfcarehero.nativeapp.ui.submitMoneyExercise
import com.selfcarehero.nativeapp.ui.theme.LocalSanctuaryStyle
import com.selfcarehero.nativeapp.ui.toggleMoneyPrivacyMask
import com.selfcarehero.nativeapp.ui.updateMoneyTransactionStatus
import java.util.Locale

@Composable
fun MoneyPillarWorkspaceOverlay(
    viewModel: SanctuaryViewModel,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val style = LocalSanctuaryStyle.current
    val appState by viewModel.appState.collectAsState()
    val today = remember(appState.lastVisitDate) { DateTimeUtils.todayStr() }
    val money = remember(appState.moneyPillar) { MoneyPillarEngine.sanitizeState(appState.moneyPillar) }
    val overview = remember(appState, today) { MoneyPillarEngine.buildOverviewSummary(appState, today) }

    val primarySections = remember {
        listOf(
            "overview" to "Overview",
            "ledger" to "Ledger",
            "ventures" to "Ventures",
            "learn" to "Learn & Tools"
        )
    }
    val activeSection = when (money.activeTab) {
        "ledger" -> "ledger"
        "ventures", "models" -> "ventures"
        "learn", "programs", "tools" -> "learn"
        else -> "overview"
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(style.bg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        // Header bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(
                    onClick = onClose,
                    modifier = Modifier
                        .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                        .semantics { contentDescription = "Close Money & Venture Pillar" }
                ) {
                    Icon(CairnIcons.ChevronLeft, contentDescription = null, tint = style.text)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Money & Venture Pillar",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        text = "${money.primaryCurrencyCode} · Personal, Earning, Business & Wealth",
                        style = MaterialTheme.typography.labelSmall,
                        color = style.text2,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            CairnSelectChip(
                label = if (money.privacyMasked) "Show" else "Mask",
                selected = money.privacyMasked,
                onClick = { viewModel.toggleMoneyPrivacyMask() }
            )
        }

        // 4 visible primary sections (no hidden horizontal overflow)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            primarySections.forEach { (sectionId, label) ->
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    CairnSelectChip(
                        label = label,
                        selected = activeSection == sectionId,
                        onClick = { viewModel.selectMoneyTab(sectionId) }
                    )
                }
            }
        }

        // Clean in-section switchers for grouped tools
        when (activeSection) {
            "ventures" -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CairnSelectChip(
                        label = "Active & Pipeline",
                        selected = money.activeTab != "models",
                        onClick = { viewModel.selectMoneyTab("ventures") }
                    )
                    CairnSelectChip(
                        label = "Business Models",
                        selected = money.activeTab == "models",
                        onClick = { viewModel.selectMoneyTab("models") }
                    )
                }
            }
            "learn" -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CairnSelectChip(
                        label = "Lessons",
                        selected = money.activeTab == "learn",
                        onClick = { viewModel.selectMoneyTab("learn") }
                    )
                    CairnSelectChip(
                        label = "Pathways",
                        selected = money.activeTab == "programs",
                        onClick = { viewModel.selectMoneyTab("programs") }
                    )
                    CairnSelectChip(
                        label = "Plan & Tools",
                        selected = money.activeTab == "tools",
                        onClick = { viewModel.selectMoneyTab("tools") }
                    )
                }
            }
        }

        CairnEditorialDivider(modifier = Modifier.padding(top = 4.dp))

        when (money.activeTab) {
            "overview" -> MoneyOverviewTab(appState, money, overview, today, viewModel)
            "ledger" -> MoneyLedgerTab(money, today, viewModel)
            "learn" -> MoneyLearnTab(money, viewModel)
            "models" -> MoneyModelsTab(money, viewModel)
            "programs" -> MoneyProgramsTab(money, viewModel)
            "ventures" -> MoneyVenturesTab(money, viewModel)
            "tools" -> MoneyPlanAndToolsTab(money, today, viewModel)
            else -> MoneyOverviewTab(appState, money, overview, today, viewModel)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MoneyOverviewTab(
    appState: AppState,
    money: MoneyPillarState,
    overview: com.selfcarehero.nativeapp.domain.MoneyPillarOverviewSummary,
    today: String,
    viewModel: SanctuaryViewModel
) {
    val style = LocalSanctuaryStyle.current
    val pal = style.categoryPalette("systems")
    val atlasBridge = remember(appState.lifeAtlasItems, appState.lifeAtlasLogs, today) {
        MoneyPillarEngine.bridgeLifeAtlasMoneySnapshots(appState, today)
    }
    val monthPrefix = today.take(7)
    val personalSummaries = remember(money, monthPrefix) {
        MoneyPillarEngine.computeLedgerSummariesByCurrency(money, MoneyFinanceScope.PERSONAL, monthPrefix)
    }
    val businessSummaries = remember(money, monthPrefix) {
        MoneyPillarEngine.computeLedgerSummariesByCurrency(money, MoneyFinanceScope.BUSINESS, monthPrefix)
    }
    val dueCommitments = remember(money.commitments, today) {
        money.commitments.filter { it.active && (it.nextDueDateStr.isBlank() || it.nextDueDateStr <= today) }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item(key = "money-overview-disclaimer") {
            CairnSunkenBox {
                Text(
                    text = MONEY_NON_ADVISORY_NOTICE,
                    style = MaterialTheme.typography.labelSmall,
                    color = style.text2
                )
            }
        }

        item(key = "money-overview-next") {
            CairnCard(borderColor = pal.border) {
                CairnSectionTitle(
                    title = "Next Calm Step",
                    subtitle = "Focus without hustle hype or financial advice",
                    categoryKey = "systems",
                    icon = CairnIcons.Coins
                )
                Text(
                    text = overview.nextSuggestedAction,
                    style = MaterialTheme.typography.bodyMedium,
                    color = style.text
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    CairnSelectChip(label = "Open Ledger", selected = false, onClick = { viewModel.selectMoneyTab("ledger") })
                    CairnSelectChip(
                        label = if (overview.hasSelectedProgramme) "Active Pathway" else "Choose Pathway",
                        selected = false,
                        onClick = { viewModel.selectMoneyTab("programs") }
                    )
                    CairnSelectChip(label = "Learn Tracks", selected = false, onClick = { viewModel.selectMoneyTab("learn") })
                }
            }
        }

        item(key = "money-overview-kpis") {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CairnStatPill(
                    label = "Active WIP",
                    value = "${overview.activeVenturesCount}/${overview.maxActiveVentures}",
                    categoryKey = if (overview.activeVenturesCount >= overview.maxActiveVentures) "health" else "systems",
                    icon = CairnIcons.Shield,
                    modifier = Modifier.weight(1f)
                )
                CairnStatPill(
                    label = "Lessons",
                    value = "${overview.lessonsCompletedCount}/${overview.totalLessonsCount}",
                    categoryKey = "learning",
                    icon = CairnIcons.BookOpen,
                    modifier = Modifier.weight(1f)
                )
                CairnStatPill(
                    label = "Runway",
                    value = overview.runwayMonthsEstimate?.let { String.format(Locale.US, "%.1fm", it) } ?: "—",
                    categoryKey = "rest",
                    icon = CairnIcons.TrendingUp,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (overview.activeWeeklyHoursCommitted > 35) {
            item(key = "money-overview-capacity-warn") {
                CairnSunkenBox(borderColor = style.warn) {
                    Text(
                        text = "Focus warning: Active ventures allocate ${overview.activeWeeklyHoursCommitted}h/week. Consider pausing one venture or trimming scope to protect health and recovery.",
                        style = MaterialTheme.typography.labelSmall,
                        color = style.text
                    )
                }
            }
        }

        item(key = "money-overview-resilience-kpis") {
            val savingsStr = overview.actualSavingsRatePercent?.let {
                String.format(Locale.US, "%.0f%%", it)
            } ?: "—"
            val targetPct = money.selfAssessment.targetSavingsRatePercent
            val emgTarget = overview.emergencyFundTargetMinor
            val personalCash = overview.personalPrimaryCashMinor
            val businessCash = overview.businessPrimaryCashMinor
            val emgRatio = if (emgTarget > 0L) (personalCash.toDouble() / emgTarget.toDouble()).toFloat().coerceIn(0f, 1f) else 0f

            CairnCard {
                Text(
                    text = "Personal Resilience Buffer (${money.primaryCurrencyCode})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text
                )
                Text(
                    text = "Personal cash only — excludes Business cash (${MoneyCurrencyHelper.formatMinor(businessCash, money.primaryCurrencyCode, money.privacyMasked)}).",
                    style = MaterialTheme.typography.labelSmall,
                    color = style.text2
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(
                        text = "Personal Savings Rate: $savingsStr (Target: $targetPct%)",
                        style = MaterialTheme.typography.bodySmall,
                        color = style.text
                    )
                    Text(
                        text = "Venture Hrs: ${overview.activeWeeklyHoursCommitted}h/wk",
                        style = MaterialTheme.typography.labelSmall,
                        color = style.text2
                    )
                }
                if (emgTarget > 0L) {
                    Text(
                        text = "Emergency Reserve: ${MoneyCurrencyHelper.formatMinor(personalCash, money.primaryCurrencyCode, money.privacyMasked)} / ${MoneyCurrencyHelper.formatMinor(emgTarget, money.primaryCurrencyCode, money.privacyMasked)} (${money.selfAssessment.emergencyRunwayTargetMonths}m goal)",
                        style = MaterialTheme.typography.labelSmall,
                        color = style.text2
                    )
                    CairnProgressTrack(progress = emgRatio, categoryKey = "systems", indicatorColor = pal.ink)
                } else {
                    Text(
                        text = "Set monthly essential expenses in Learn & Tools → Plan & Tools to compute your ${money.selfAssessment.emergencyRunwayTargetMonths}-month emergency buffer target.",
                        style = MaterialTheme.typography.labelSmall,
                        color = style.text2
                    )
                }
            }
        }

        if (dueCommitments.isNotEmpty()) {
            item(key = "money-overview-due-commitments") {
                CairnCard(borderColor = style.warn) {
                    Text(
                        text = "Due Recurring Commitments (${dueCommitments.size})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text
                    )
                    dueCommitments.take(4).forEach { cm ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(cm.title, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium, color = style.text)
                                Text(
                                    "${cm.scope.label} · ${MoneyCurrencyHelper.formatMinor(cm.amountMinor, cm.currencyCode, money.privacyMasked, showCode = true)} · due ${cm.nextDueDateStr.ifBlank { today }}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = style.text2
                                )
                            }
                            CairnSelectChip(
                                label = "Log Paid",
                                selected = false,
                                onClick = { viewModel.logMoneyCommitmentNow(cm.id) }
                            )
                        }
                    }
                }
            }
        }

        item(key = "money-overview-currency") {
            CairnCard {
                Text(
                    text = "Primary Currency",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(MoneyCurrencyHelper.supportedCurrencies, key = { it.code }) { spec ->
                        CairnSelectChip(
                            label = "${spec.code} (${spec.symbol})",
                            selected = money.primaryCurrencyCode == spec.code,
                            onClick = { viewModel.setMoneyPrimaryCurrency(spec.code) }
                        )
                    }
                }
            }
        }

        items(overview.currencySummaries, key = { "curr-${it.currencyCode}" }) { s ->
            val pSplit = personalSummaries.firstOrNull { it.currencyCode == s.currencyCode }
            val bSplit = businessSummaries.firstOrNull { it.currencyCode == s.currencyCode }
            val fxDisplay = remember(s.currencyCode, s.liquidCashMinor, money.primaryCurrencyCode, money.optInFxRates) {
                if (s.currencyCode != money.primaryCurrencyCode) {
                    MoneyPillarEngine.convertDisplayOnlyWithUserRate(
                        amountMinor = s.liquidCashMinor,
                        fromCurrency = s.currencyCode,
                        toCurrency = money.primaryCurrencyCode,
                        rates = money.optInFxRates
                    )
                } else null
            }

            CairnCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${s.currencyCode} Ledger Snapshot (${today.take(7)})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text
                    )
                    CairnTagBadge(
                        text = s.currencyCode,
                        tint = pal.ink,
                        background = pal.soft,
                        border = pal.border
                    )
                }
                Text(
                    text = "Liquid Cash: ${MoneyCurrencyHelper.formatMinor(s.liquidCashMinor, s.currencyCode, money.privacyMasked)} · Net Worth: ${MoneyCurrencyHelper.formatMinor(s.netWorthMinor, s.currencyCode, money.privacyMasked)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = style.text
                )
                if (fxDisplay != null) {
                    Text(
                        text = "≈ ${MoneyCurrencyHelper.formatMinor(fxDisplay.first, money.primaryCurrencyCode, money.privacyMasked, showCode = true)} (Display estimate · user rate as of ${fxDisplay.second.asOfDate})",
                        style = MaterialTheme.typography.labelSmall,
                        color = style.emberText
                    )
                }
                Text(
                    text = "Received Income: ${MoneyCurrencyHelper.formatMinor(s.receivedIncomeMinor, s.currencyCode, money.privacyMasked)} (Expected: ${MoneyCurrencyHelper.formatMinor(s.expectedIncomeMinor, s.currencyCode, money.privacyMasked)})",
                    style = MaterialTheme.typography.labelSmall,
                    color = style.text2
                )
                Text(
                    text = "Paid Expense: ${MoneyCurrencyHelper.formatMinor(s.paidExpenseMinor, s.currencyCode, money.privacyMasked)} (Committed: ${MoneyCurrencyHelper.formatMinor(s.committedExpenseMinor, s.currencyCode, money.privacyMasked)})",
                    style = MaterialTheme.typography.labelSmall,
                    color = style.text2
                )
                Text(
                    text = "Operating Net (excl. owner transfers): ${MoneyCurrencyHelper.formatMinor(s.realizedNetProfitMinor, s.currencyCode, money.privacyMasked)}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Medium,
                    color = style.text
                )
                if (pSplit != null && bSplit != null) {
                    CairnSunkenBox {
                        Text(
                            text = "Personal Cash: ${MoneyCurrencyHelper.formatMinor(pSplit.liquidCashMinor, s.currencyCode, money.privacyMasked)} · Business Cash: ${MoneyCurrencyHelper.formatMinor(bSplit.liquidCashMinor, s.currencyCode, money.privacyMasked)} · Biz Net: ${MoneyCurrencyHelper.formatMinor(bSplit.realizedNetProfitMinor, s.currencyCode, money.privacyMasked)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = style.text2
                        )
                    }
                }
            }
        }

        item(key = "money-overview-programme") {
            CairnCard {
                Text(
                    text = overview.activeProgrammeTitle,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text
                )
                val ratio = if (overview.activeProgrammeTotal > 0) {
                    overview.activeProgrammeDone.toFloat() / overview.activeProgrammeTotal.toFloat()
                } else 0f
                CairnProgressTrack(progress = ratio, categoryKey = "systems", indicatorColor = pal.ink)
                Text(
                    text = "${overview.activeProgrammeDone}/${overview.activeProgrammeTotal} milestones checked · Zero clients at day 90 is valid data.",
                    style = MaterialTheme.typography.labelSmall,
                    color = style.text2
                )
            }
        }

        item(key = "money-overview-atlas-bridge") {
            CairnCard {
                Text(
                    text = "Life Atlas Money Trackers (${atlasBridge.size})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text
                )
                if (atlasBridge.isEmpty()) {
                    Text(
                        text = "No Money & Assets trackers installed in Life Atlas yet. Existing trackers bridge here read-only without duplication.",
                        style = MaterialTheme.typography.bodySmall,
                        color = style.text2
                    )
                } else {
                    atlasBridge.take(5).forEach { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = row.title,
                                style = MaterialTheme.typography.bodySmall,
                                color = style.text,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = row.statusText,
                                style = MaterialTheme.typography.labelSmall,
                                color = style.text2
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MoneyLedgerTab(
    money: MoneyPillarState,
    today: String,
    viewModel: SanctuaryViewModel
) {
    val style = LocalSanctuaryStyle.current
    var scopeFilter by remember { mutableStateOf<MoneyFinanceScope?>(null) }

    var acctName by remember { mutableStateOf("") }
    var acctOpening by remember { mutableStateOf("0") }
    var acctScope by remember { mutableStateOf(MoneyFinanceScope.PERSONAL) }
    var acctKind by remember { mutableStateOf(MoneyAccountKind.BANK) }
    var acctCurrency by remember(money.primaryCurrencyCode) { mutableStateOf(money.primaryCurrencyCode) }

    var txAmount by remember { mutableStateOf("") }
    var txCategory by remember { mutableStateOf("") }
    var txNote by remember { mutableStateOf("") }
    var txScope by remember { mutableStateOf(MoneyFinanceScope.PERSONAL) }
    var txDirection by remember { mutableStateOf(MoneyTxDirection.EXPENSE) }
    var txStatus by remember { mutableStateOf(MoneyTxStatus.PAID) }
    var txCurrency by remember { mutableStateOf(money.primaryCurrencyCode) }
    var txAccountId by remember { mutableStateOf<String?>(null) }
    var txToAccountId by remember { mutableStateOf<String?>(null) }

    var commitTitle by remember { mutableStateOf("") }
    var commitAmt by remember { mutableStateOf("") }
    var commitCadence by remember { mutableStateOf("30") }
    var capCat by remember { mutableStateOf("") }
    var capAmt by remember { mutableStateOf("") }

    val activeAccounts = remember(money.accounts) { money.accounts.filter { !it.archived } }
    val matchingFromAccounts = remember(activeAccounts, txCurrency) {
        activeAccounts.filter { it.currencyCode.equals(txCurrency, ignoreCase = true) }
    }
    val needsDestinationAccount = txDirection == MoneyTxDirection.TRANSFER ||
        txDirection == MoneyTxDirection.OWNER_CONTRIBUTION ||
        txDirection == MoneyTxDirection.OWNER_DRAW

    val budgetRows = remember(money.budgetCaps, money.transactions, today) {
        MoneyPillarEngine.computeBudgetStatuses(money, today.take(7))
    }
    val visibleTx = remember(money.transactions, scopeFilter) {
        money.transactions.filter { scopeFilter == null || it.scope == scopeFilter }.take(50)
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item(key = "ledger-scope-filter") {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                CairnSelectChip(label = "All", selected = scopeFilter == null, onClick = { scopeFilter = null })
                CairnSelectChip(label = "Personal", selected = scopeFilter == MoneyFinanceScope.PERSONAL, onClick = { scopeFilter = MoneyFinanceScope.PERSONAL })
                CairnSelectChip(label = "Business", selected = scopeFilter == MoneyFinanceScope.BUSINESS, onClick = { scopeFilter = MoneyFinanceScope.BUSINESS })
            }
        }

        item(key = "ledger-add-tx") {
            CairnCard {
                Text("Log Transaction", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = style.text)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    MoneyFinanceScope.entries.forEach { sc ->
                        CairnSelectChip(label = sc.label, selected = txScope == sc, onClick = { txScope = sc })
                    }
                    MoneyTxDirection.entries.forEach { dir ->
                        CairnSelectChip(
                            label = dir.label,
                            selected = txDirection == dir,
                            onClick = {
                                txDirection = dir
                                txStatus = if (dir == MoneyTxDirection.INCOME) MoneyTxStatus.RECEIVED else MoneyTxStatus.PAID
                            }
                        )
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        MoneyTxStatus.RECEIVED,
                        MoneyTxStatus.EXPECTED,
                        MoneyTxStatus.INVOICED,
                        MoneyTxStatus.PAID,
                        MoneyTxStatus.COMMITTED,
                        MoneyTxStatus.RECURRING_DUE
                    ).forEach { st ->
                        CairnSelectChip(label = st.label, selected = txStatus == st, onClick = { txStatus = st })
                    }
                }
                OutlinedTextField(
                    value = txAmount,
                    onValueChange = { txAmount = it },
                    label = { Text("Amount ($txCurrency)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = txCategory,
                        onValueChange = { txCategory = it },
                        label = { Text("Category") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = txCurrency,
                        onValueChange = { txCurrency = it.uppercase().take(3) },
                        label = { Text("Curr") },
                        singleLine = true,
                        modifier = Modifier.weight(0.45f)
                    )
                }
                if (matchingFromAccounts.isNotEmpty()) {
                    Text("Source Account ($txCurrency):", style = MaterialTheme.typography.labelSmall, color = style.text2)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        matchingFromAccounts.forEach { a ->
                            CairnSelectChip(
                                label = "${a.name} (${a.scope.label})",
                                selected = txAccountId == a.id,
                                onClick = { txAccountId = if (txAccountId == a.id) null else a.id }
                            )
                        }
                    }
                }
                if (needsDestinationAccount && matchingFromAccounts.size >= 2) {
                    Text("Destination Account ($txCurrency):", style = MaterialTheme.typography.labelSmall, color = style.text2)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        matchingFromAccounts.filter { it.id != txAccountId }.forEach { a ->
                            CairnSelectChip(
                                label = "To: ${a.name} (${a.scope.label})",
                                selected = txToAccountId == a.id,
                                onClick = { txToAccountId = if (txToAccountId == a.id) null else a.id }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = txNote,
                    onValueChange = { txNote = it },
                    label = { Text("Note / Counterparty") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                CairnPrimaryButton(
                    onClick = {
                        val minor = MoneyCurrencyHelper.parseToMinorUnits(txAmount, txCurrency)
                        if (minor != null && minor > 0L) {
                            val resolvedFrom = txAccountId ?: matchingFromAccounts.firstOrNull {
                                it.scope == txScope
                            }?.id ?: matchingFromAccounts.firstOrNull()?.id
                            viewModel.addMoneyTransaction(
                                dateStr = today,
                                scope = txScope,
                                direction = txDirection,
                                status = txStatus,
                                amountMinor = minor,
                                currencyCode = txCurrency,
                                category = txCategory,
                                accountId = resolvedFrom,
                                toAccountId = if (needsDestinationAccount) txToAccountId else null,
                                note = txNote
                            )
                            txAmount = ""
                            txCategory = ""
                            txNote = ""
                            txToAccountId = null
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Save Entry", style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        item(key = "ledger-accounts") {
            CairnCard {
                Text("Accounts (${activeAccounts.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = style.text)
                activeAccounts.forEach { acct ->
                    val bal = MoneyPillarEngine.computeAccountBalanceMinor(acct, money.transactions)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text("${acct.name} · ${acct.scope.label} ${acct.kind.label}", style = MaterialTheme.typography.bodySmall, color = style.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(MoneyCurrencyHelper.formatMinor(bal, acct.currencyCode, money.privacyMasked, showCode = true), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Medium, color = style.text2)
                        }
                        CairnSelectChip(label = "Archive", selected = false, onClick = { viewModel.archiveMoneyAccount(acct.id) })
                    }
                }
                OutlinedTextField(value = acctName, onValueChange = { acctName = it }, label = { Text("New account name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = acctOpening, onValueChange = { acctOpening = it }, label = { Text("Opening ($acctCurrency)") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = acctCurrency, onValueChange = { acctCurrency = it.uppercase().take(3) }, label = { Text("Curr") }, singleLine = true, modifier = Modifier.weight(0.45f))
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    MoneyFinanceScope.entries.forEach { sc -> CairnSelectChip(label = sc.label, selected = acctScope == sc, onClick = { acctScope = sc }) }
                    MoneyAccountKind.entries.forEach { k -> CairnSelectChip(label = k.label, selected = acctKind == k, onClick = { acctKind = k }) }
                }
                CairnSecondaryButton(
                    onClick = {
                        val curr = MoneyCurrencyHelper.normalizeCode(acctCurrency)
                        val opening = MoneyCurrencyHelper.parseToMinorUnits(acctOpening, curr) ?: 0L
                        viewModel.addMoneyAccount(acctName, acctScope, acctKind, curr, opening)
                        acctName = ""
                        acctOpening = "0"
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Add Account")
                }
            }
        }

        item(key = "ledger-budgets-commitments") {
            CairnCard {
                Text("Budget Caps & Commitments", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = style.text)
                budgetRows.forEach { row ->
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${row.cap.category} (${row.cap.scope.label})", style = MaterialTheme.typography.labelMedium, color = style.text)
                                Text(
                                    "${MoneyCurrencyHelper.formatMinor(row.actualSpentMinor, row.cap.currencyCode, money.privacyMasked)} / ${MoneyCurrencyHelper.formatMinor(row.cap.monthlyCapMinor, row.cap.currencyCode, money.privacyMasked)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (row.overBudget) style.ember else style.text2
                                )
                            }
                            CairnSelectChip(label = "Remove", selected = false, onClick = { viewModel.deleteMoneyBudgetCap(row.cap.id) })
                        }
                        CairnProgressTrack(progress = row.ratio.coerceIn(0f, 1f), categoryKey = if (row.overBudget) "health" else "systems")
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = capCat, onValueChange = { capCat = it }, label = { Text("Budget category") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = capAmt, onValueChange = { capAmt = it }, label = { Text("Cap") }, singleLine = true, modifier = Modifier.weight(0.6f))
                }
                CairnSecondaryButton(
                    onClick = {
                        val cap = MoneyCurrencyHelper.parseToMinorUnits(capAmt, money.primaryCurrencyCode) ?: 0L
                        if (cap > 0L) {
                            viewModel.addMoneyBudgetCap(scopeFilter ?: MoneyFinanceScope.PERSONAL, capCat, money.primaryCurrencyCode, cap)
                            capCat = ""; capAmt = ""
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Set Monthly Budget Cap") }

                CairnEditorialDivider(modifier = Modifier.padding(vertical = 4.dp))
                money.commitments.filter { it.active }.forEach { cm ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 6.dp)) {
                            Text("${cm.title} (every ${cm.cadenceDays}d)", style = MaterialTheme.typography.bodySmall, color = style.text)
                            Text("${MoneyCurrencyHelper.formatMinor(cm.amountMinor, cm.currencyCode, money.privacyMasked, showCode = true)} · next ${cm.nextDueDateStr.ifBlank { today }}", style = MaterialTheme.typography.labelSmall, color = style.text2)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            CairnSelectChip(label = "Log Due", selected = false, onClick = { viewModel.logMoneyCommitmentNow(cm.id) })
                            CairnSelectChip(label = "Pause", selected = false, onClick = { viewModel.deactivateMoneyCommitment(cm.id) })
                        }
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = commitTitle, onValueChange = { commitTitle = it }, label = { Text("Recurring bill") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = commitAmt, onValueChange = { commitAmt = it }, label = { Text("Amt") }, singleLine = true, modifier = Modifier.weight(0.55f))
                    OutlinedTextField(value = commitCadence, onValueChange = { commitCadence = it }, label = { Text("Days") }, singleLine = true, modifier = Modifier.weight(0.45f))
                }
                CairnSecondaryButton(
                    onClick = {
                        val amt = MoneyCurrencyHelper.parseToMinorUnits(commitAmt, money.primaryCurrencyCode) ?: 0L
                        val days = (commitCadence.toIntOrNull() ?: 30).coerceIn(1, 365)
                        if (amt > 0L) {
                            viewModel.addMoneyCommitment(commitTitle, scopeFilter ?: MoneyFinanceScope.PERSONAL, amt, money.primaryCurrencyCode, days, today, "Bills", true)
                            commitTitle = ""; commitAmt = ""
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Add Recurring Commitment") }
            }
        }

        items(visibleTx, key = { it.id }) { tx ->
            CairnCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${tx.category} · ${tx.direction.label}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, color = style.text)
                        Text("${tx.dateStr} · ${tx.scope.label} · ${tx.status.label}${if (tx.note.isNotBlank()) " · ${tx.note}" else ""}", style = MaterialTheme.typography.labelSmall, color = style.text2, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                    Text(
                        MoneyCurrencyHelper.formatMinor(tx.amountMinor, tx.currencyCode, money.privacyMasked, showCode = true),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text
                    )
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (!tx.status.isSettled && tx.status != MoneyTxStatus.CANCELLED) {
                        val settleTarget = if (tx.direction == MoneyTxDirection.INCOME) MoneyTxStatus.RECEIVED else MoneyTxStatus.PAID
                        CairnSelectChip(label = "Mark ${settleTarget.label}", selected = false, onClick = { viewModel.updateMoneyTransactionStatus(tx.id, settleTarget) })
                        CairnSelectChip(label = "Cancel", selected = false, onClick = { viewModel.updateMoneyTransactionStatus(tx.id, MoneyTxStatus.CANCELLED) })
                    }
                    CairnSelectChip(label = "Remove Entry", selected = false, onClick = { viewModel.deleteMoneyTransaction(tx.id) })
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MoneyLearnTab(money: MoneyPillarState, viewModel: SanctuaryViewModel) {
    val style = LocalSanctuaryStyle.current
    val activeTrack = MoneyPillarCurriculumCatalog.trackById(money.selectedTrackId)
        ?: MoneyPillarCurriculumCatalog.tracks.firstOrNull()
    val trackLessons = activeTrack?.let { MoneyPillarCurriculumCatalog.lessonsForTrack(it.id) }.orEmpty()
    val activeLesson = MoneyPillarCurriculumCatalog.lessonById(money.selectedLessonId)
        ?: trackLessons.firstOrNull()

    var selectedOption by remember(activeLesson?.id) { mutableStateOf<Int?>(null) }
    var numericInput by remember(activeLesson?.id) { mutableStateOf("") }
    var reflectionInput by remember(activeLesson?.id) { mutableStateOf("") }
    var feedbackMsg by remember(activeLesson?.id) { mutableStateOf<String?>(null) }
    var feedbackOk by remember(activeLesson?.id) { mutableStateOf(false) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item(key = "learn-tracks") {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(MoneyPillarCurriculumCatalog.tracks, key = { it.id }) { trk ->
                    CairnSelectChip(
                        label = "${trk.order}. ${trk.title.substringBefore(" &").substringBefore(",")}",
                        selected = trk.id == activeTrack?.id,
                        onClick = { viewModel.selectMoneyTrackAndLesson(trk.id) }
                    )
                }
            }
        }

        if (activeTrack != null) {
            item(key = "learn-track-lessons") {
                CairnCard {
                    Text(activeTrack.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = style.text)
                    Text(activeTrack.subtitle, style = MaterialTheme.typography.bodySmall, color = style.text2)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        trackLessons.forEach { l ->
                            val done = money.lessonProgress[l.id]?.exercisePassed == true
                            CairnSelectChip(
                                label = "${if (done) "✓ " else ""}${l.order}. ${l.title.take(22)}",
                                selected = l.id == activeLesson?.id,
                                onClick = { viewModel.selectMoneyTrackAndLesson(activeTrack.id, l.id) }
                            )
                        }
                    }
                }
            }
        }

        if (activeLesson != null) {
            item(key = "learn-active-lesson") {
                val ex = activeLesson.exercise
                CairnCard {
                    Text(activeLesson.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = style.text)
                    Text("${activeLesson.estimatedMinutes} min read & check", style = MaterialTheme.typography.labelSmall, color = style.text2)
                    Text(activeLesson.coreConcept, style = MaterialTheme.typography.bodyMedium, color = style.text)
                    CairnSunkenBox {
                        Text("Practical Action: ${activeLesson.practicalAction}", style = MaterialTheme.typography.bodySmall, color = style.text)
                    }
                    Text("Honest Caveat: ${activeLesson.honestCaveat}", style = MaterialTheme.typography.labelSmall, color = style.text2)
                    CairnEditorialDivider(modifier = Modifier.padding(vertical = 4.dp))
                    Text(ex.prompt, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, color = style.text)

                    when (ex.kind) {
                        MoneyExerciseKind.MULTIPLE_CHOICE, MoneyExerciseKind.DECISION_CHECK -> {
                            ex.options.forEachIndexed { idx, opt ->
                                Surface(
                                    shape = RoundedCornerShape(style.controlCorner),
                                    color = if (selectedOption == idx) style.categoryPalette("learning").soft else style.surface,
                                    border = BorderStroke(1.dp, if (selectedOption == idx) style.categoryPalette("learning").border else style.line),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .clickable(role = Role.RadioButton) { selectedOption = idx }
                                ) {
                                    Text(opt, style = MaterialTheme.typography.bodySmall, color = style.text, modifier = Modifier.padding(12.dp))
                                }
                            }
                        }
                        MoneyExerciseKind.UNIT_ECONOMICS_CALC -> {
                            OutlinedTextField(
                                value = numericInput,
                                onValueChange = { numericInput = it },
                                label = { Text("Your numeric answer") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text(ex.rubricHint, style = MaterialTheme.typography.labelSmall, color = style.text2)
                        }
                        MoneyExerciseKind.REFLECTION -> {
                            OutlinedTextField(
                                value = reflectionInput,
                                onValueChange = { reflectionInput = it },
                                label = { Text("Applied reflection (min 20 chars)") },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text(ex.rubricHint, style = MaterialTheme.typography.labelSmall, color = style.text2)
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CairnPrimaryButton(
                            onClick = {
                                viewModel.submitMoneyExercise(
                                    lessonId = activeLesson.id,
                                    selectedOptionIndex = selectedOption,
                                    numericRaw = numericInput,
                                    reflectionText = reflectionInput
                                ) { ok, msg ->
                                    feedbackOk = ok
                                    feedbackMsg = msg
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("Check Answer") }
                        CairnSecondaryButton(
                            onClick = { viewModel.saveMoneyLessonToRecall(activeLesson.id) }
                        ) { Text("Recall") }
                    }

                    if (!feedbackMsg.isNullOrBlank()) {
                        CairnSunkenBox {
                            Text(
                                text = (if (feedbackOk) "Passed — " else "Try Again — ") + feedbackMsg.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = style.text
                            )
                        }
                    }
                }
            }
        }

        item(key = "learn-competencies") {
            CairnCard {
                Text("Competency Stages (0–6 Evidence-Backed)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = style.text)
                MoneyPillarCurriculumCatalog.competencies.forEach { cmp ->
                    val lvl = money.competencyStages[cmp.id] ?: 0
                    val stage = MoneyCompetencyStage.entries.firstOrNull { it.level == lvl } ?: MoneyCompetencyStage.UNSTARTED
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(cmp.title, style = MaterialTheme.typography.labelMedium, color = style.text, modifier = Modifier.weight(1f))
                            Text("${stage.level}/6 ${stage.label}", style = MaterialTheme.typography.labelSmall, color = style.text2)
                        }
                        CairnProgressTrack(progress = lvl / 6f, categoryKey = "learning")
                    }
                }
            }
        }
    }
}

/**
 * Reusable entry card surfaced on GrowthScreen, TodayScreen, and cross-linked from PersonalDev.
 * Does not alter GrowthHub (14) or SanctuaryRoute (12).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MoneyPillarEntryCard(
    appState: AppState,
    todayStr: String,
    viewModel: SanctuaryViewModel,
    compactMode: Boolean = false
) {
    val style = LocalSanctuaryStyle.current
    val pal = style.categoryPalette("systems")
    val summary = remember(appState.moneyPillar, appState.lifeAtlasItems, todayStr) {
        MoneyPillarEngine.buildOverviewSummary(appState, todayStr)
    }

    Surface(
        shape = RoundedCornerShape(style.controlCorner),
        color = pal.soft,
        border = BorderStroke(1.dp, pal.border),
        tonalElevation = 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(role = Role.Button) { viewModel.openMoneyPillar("overview") }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = if (compactMode) 10.dp else 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CategoryIconTile(category = "systems", size = CategoryTileSize.SM)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Money & Venture Pillar",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = pal.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${summary.primaryCurrency} · ${summary.lessonsCompletedCount}/${summary.totalLessonsCount} lessons · WIP ${summary.activeVenturesCount}/${summary.maxActiveVentures}",
                            style = MaterialTheme.typography.labelSmall,
                            color = style.text2,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                CairnTagBadge(
                    text = "${summary.activeProgrammeDone}/${summary.activeProgrammeTotal}",
                    tint = pal.ink,
                    background = style.surface,
                    border = pal.border
                )
            }
            if (!compactMode) {
                Text(
                    text = "Personal finance, multi-currency ledger, 10 business models, M0–M8 editing path, ventures & wealth literacy (educational only).",
                    style = MaterialTheme.typography.bodySmall,
                    color = style.text2
                )
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Next: ${summary.nextSuggestedAction}",
                    style = MaterialTheme.typography.labelSmall,
                    color = style.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
