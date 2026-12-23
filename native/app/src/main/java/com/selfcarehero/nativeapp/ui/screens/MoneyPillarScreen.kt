package com.selfcarehero.nativeapp.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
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
import com.selfcarehero.nativeapp.domain.MoneyPillarOverviewSummary
import com.selfcarehero.nativeapp.domain.MoneyPillarState
import com.selfcarehero.nativeapp.domain.MoneyTransaction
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
import com.selfcarehero.nativeapp.ui.updateMoneyTransaction
import com.selfcarehero.nativeapp.ui.updateMoneyTransactionStatus
import java.util.Locale

internal object MoneyWorkspaceNavigation {
    val primarySections: List<Pair<String, String>> = listOf(
        "overview" to "Overview",
        "ledger" to "Ledger",
        "ventures" to "Ventures",
        "learn" to "Learn & Tools"
    )

    fun resolvePrimarySection(activeTab: String): String = when (activeTab) {
        "ledger" -> "ledger"
        "ventures", "models" -> "ventures"
        "learn", "programs", "tools" -> "learn"
        else -> "overview"
    }

    fun secondaryLabelForSection(section: String): String? = when (section) {
        "ledger" -> "Ledger Records"
        "ventures" -> "Ventures & Models"
        "learn" -> "Education & Planning (separate from ledger)"
        else -> null
    }
}

private enum class MoneyLedgerSubsection(val id: String, val label: String) {
    TRANSACTIONS("transactions", "Transactions"),
    ACCOUNTS("accounts", "Accounts"),
    BUDGETS("budgets", "Budgets"),
    COMMITMENTS("commitments", "Commitments")
}

@OptIn(ExperimentalLayoutApi::class)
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

    val activeSection = MoneyWorkspaceNavigation.resolvePrimarySection(money.activeTab)
    var ledgerSubId by rememberSaveable { mutableStateOf(MoneyLedgerSubsection.TRANSACTIONS.id) }
    val ledgerSub = MoneyLedgerSubsection.entries.firstOrNull { it.id == ledgerSubId }
        ?: MoneyLedgerSubsection.TRANSACTIONS

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(style.bg)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Header bar (compact, accessible, never clips)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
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
                        text = "Money & Ventures",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        text = "${money.primaryCurrencyCode} · Personal, Business & Learning",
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

        // Responsive 4-destination primary navigation:
        // deliberate 2x2 grid on narrow phones (< 380dp) so labels never clip or shrink.
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp)
        ) {
            val useTwoByTwo = maxWidth < 380.dp
            if (useTwoByTwo) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        MoneyWorkspaceNavigation.primarySections.take(2).forEach { (id, label) ->
                            MoneyPrimaryNavButton(
                                label = label,
                                isSelected = activeSection == id,
                                onClick = { viewModel.selectMoneyTab(id) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        MoneyWorkspaceNavigation.primarySections.drop(2).forEach { (id, label) ->
                            MoneyPrimaryNavButton(
                                label = label,
                                isSelected = activeSection == id,
                                onClick = { viewModel.selectMoneyTab(id) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MoneyWorkspaceNavigation.primarySections.forEach { (id, label) ->
                        MoneyPrimaryNavButton(
                            label = label,
                            isSelected = activeSection == id,
                            onClick = { viewModel.selectMoneyTab(id) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Explicit secondary subsection switcher with clear grouping label & wrapping FlowRow
        val secLabel = MoneyWorkspaceNavigation.secondaryLabelForSection(activeSection)
        if (secLabel != null) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = secLabel,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Medium,
                    color = style.text2,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    when (activeSection) {
                        "ledger" -> {
                            val activeAcctCount = money.accounts.count { !it.archived }
                            val activeCommitCount = money.commitments.count { it.active }
                            MoneyLedgerSubsection.entries.forEach { sub ->
                                val count = when (sub) {
                                    MoneyLedgerSubsection.TRANSACTIONS -> money.transactions.size
                                    MoneyLedgerSubsection.ACCOUNTS -> activeAcctCount
                                    MoneyLedgerSubsection.BUDGETS -> money.budgetCaps.size
                                    MoneyLedgerSubsection.COMMITMENTS -> activeCommitCount
                                }
                                CairnSelectChip(
                                    label = "${sub.label} ($count)",
                                    selected = ledgerSub == sub,
                                    onClick = { ledgerSubId = sub.id }
                                )
                            }
                        }
                        "ventures" -> {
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
                        "learn" -> {
                            CairnSelectChip(
                                label = "Lessons",
                                selected = money.activeTab == "learn",
                                onClick = { viewModel.selectMoneyTab("learn") }
                            )
                            CairnSelectChip(
                                label = "Programmes",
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
            }
        }

        CairnEditorialDivider(modifier = Modifier.padding(top = 4.dp))

        // Inner scrollable container owns imePadding so top chrome stays anchored cleanly.
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .imePadding()
        ) {
            when (money.activeTab) {
                "overview" -> MoneyOverviewTab(appState, money, overview, today, viewModel)
                "ledger" -> MoneyLedgerTab(
                    money = money,
                    today = today,
                    activeSub = ledgerSub,
                    viewModel = viewModel
                )
                "learn" -> MoneyLearnTab(money, viewModel)
                "models" -> MoneyModelsTab(money, viewModel)
                "programs" -> MoneyProgramsTab(money, viewModel)
                "ventures" -> MoneyVenturesTab(money, viewModel)
                "tools" -> MoneyPlanAndToolsTab(money, today, viewModel)
                else -> MoneyOverviewTab(appState, money, overview, today, viewModel)
            }
        }
    }
}

@Composable
private fun MoneyPrimaryNavButton(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val style = LocalSanctuaryStyle.current
    val bg = if (isSelected) style.primary else style.surfaceSunken
    val fg = if (isSelected) style.onPrimary else style.text2
    val bd = if (isSelected) style.primary else style.line

    Surface(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(style.smallCorner))
            .clickable(role = Role.Tab, onClick = onClick)
            .semantics {
                role = Role.Tab
                this.selected = isSelected
                contentDescription = label
                if (isSelected) stateDescription = "Selected"
            },
        shape = RoundedCornerShape(style.smallCorner),
        color = bg,
        border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, bd),
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
            if (isSelected) {
                Box(
                    modifier = Modifier
                        .padding(top = 3.dp)
                        .fillMaxWidth(0.45f)
                        .height(2.dp)
                        .clip(RoundedCornerShape(1.dp))
                        .background(style.ember)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MoneyOverviewTab(
    appState: AppState,
    money: MoneyPillarState,
    overview: MoneyPillarOverviewSummary,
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
    val primaryPersonal = personalSummaries.firstOrNull { it.currencyCode == money.primaryCurrencyCode }
    val primaryBusiness = businessSummaries.firstOrNull { it.currencyCode == money.primaryCurrencyCode }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        // 1. Personal vs Business Distinction (never blend)
        item(key = "money-overview-separation") {
            CairnCard(borderColor = pal.border) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Personal vs Business (${money.primaryCurrencyCode})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text,
                        modifier = Modifier.weight(1f)
                    )
                    CairnTagBadge(
                        text = "Isolated",
                        tint = pal.ink,
                        background = pal.soft,
                        border = pal.border
                    )
                }
                Text(
                    text = "Personal runway and savings always exclude Business cash. Owner draws/deposits are tracked separately from income and expenses.",
                    style = MaterialTheme.typography.labelSmall,
                    color = style.text2
                )
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val stack = maxWidth < 340.dp
                    if (stack) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            MoneyScopeSummaryTile(
                                title = "Personal",
                                cashText = MoneyCurrencyHelper.formatMinor(
                                    overview.personalPrimaryCashMinor,
                                    money.primaryCurrencyCode,
                                    money.privacyMasked,
                                    showCode = true
                                ),
                                netText = "Net: ${MoneyCurrencyHelper.formatMinor(primaryPersonal?.realizedNetProfitMinor ?: 0L, money.primaryCurrencyCode, money.privacyMasked)}",
                                caption = "Settled cash excl. business",
                                modifier = Modifier.fillMaxWidth()
                            )
                            MoneyScopeSummaryTile(
                                title = "Business",
                                cashText = MoneyCurrencyHelper.formatMinor(
                                    overview.businessPrimaryCashMinor,
                                    money.primaryCurrencyCode,
                                    money.privacyMasked,
                                    showCode = true
                                ),
                                netText = "Profit: ${MoneyCurrencyHelper.formatMinor(primaryBusiness?.realizedNetProfitMinor ?: 0L, money.primaryCurrencyCode, money.privacyMasked)}",
                                caption = "Owner draws: ${MoneyCurrencyHelper.formatMinor(primaryBusiness?.ownerDrawMinor ?: 0L, money.primaryCurrencyCode, money.privacyMasked)}",
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            MoneyScopeSummaryTile(
                                title = "Personal",
                                cashText = MoneyCurrencyHelper.formatMinor(
                                    overview.personalPrimaryCashMinor,
                                    money.primaryCurrencyCode,
                                    money.privacyMasked
                                ),
                                netText = "Net: ${MoneyCurrencyHelper.formatMinor(primaryPersonal?.realizedNetProfitMinor ?: 0L, money.primaryCurrencyCode, money.privacyMasked)}",
                                caption = "Excludes business",
                                modifier = Modifier.weight(1f)
                            )
                            MoneyScopeSummaryTile(
                                title = "Business",
                                cashText = MoneyCurrencyHelper.formatMinor(
                                    overview.businessPrimaryCashMinor,
                                    money.primaryCurrencyCode,
                                    money.privacyMasked
                                ),
                                netText = "Profit: ${MoneyCurrencyHelper.formatMinor(primaryBusiness?.realizedNetProfitMinor ?: 0L, money.primaryCurrencyCode, money.privacyMasked)}",
                                caption = "Draws: ${MoneyCurrencyHelper.formatMinor(primaryBusiness?.ownerDrawMinor ?: 0L, money.primaryCurrencyCode, money.privacyMasked)}",
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // 2. Currency-separated cash summaries & non-swipe primary currency selector
        item(key = "money-overview-currency") {
            CairnCard {
                Text(
                    text = "Primary Display Currency",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text
                )
                Text(
                    text = "Native balances are never silently summed across currencies.",
                    style = MaterialTheme.typography.labelSmall,
                    color = style.text2
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MoneyCurrencyHelper.supportedCurrencies.forEach { spec ->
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
                        text = "${s.currencyCode} Cash Snapshot ($monthPrefix)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text,
                        modifier = Modifier.weight(1f)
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
                        text = "≈ ${MoneyCurrencyHelper.formatMinor(fxDisplay.first, money.primaryCurrencyCode, money.privacyMasked, showCode = true)} (user rate as of ${fxDisplay.second.asOfDate})",
                        style = MaterialTheme.typography.labelSmall,
                        color = style.emberText
                    )
                }
                Text(
                    text = "Received Income: ${MoneyCurrencyHelper.formatMinor(s.receivedIncomeMinor, s.currencyCode, money.privacyMasked)} · Expected: ${MoneyCurrencyHelper.formatMinor(s.expectedIncomeMinor, s.currencyCode, money.privacyMasked)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = style.text2
                )
                Text(
                    text = "Paid Expense: ${MoneyCurrencyHelper.formatMinor(s.paidExpenseMinor, s.currencyCode, money.privacyMasked)} · Committed: ${MoneyCurrencyHelper.formatMinor(s.committedExpenseMinor, s.currencyCode, money.privacyMasked)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = style.text2
                )
            }
        }

        // 3. Financial health measures (honest empty states & plain explanations)
        item(key = "money-overview-health") {
            val runwayVal = overview.runwayMonthsEstimate?.let {
                String.format(Locale.US, "%.1f mo", it)
            } ?: "Insufficient data"
            val runwayHelp = if (overview.runwayMonthsEstimate == null) {
                "Set monthly essential expenses in Learn & Tools → Plan & Tools."
            } else {
                "Based on personal liquid cash ÷ essential monthly burn (excludes business cash)."
            }
            val savingsVal = overview.actualSavingsRatePercent?.let {
                String.format(Locale.US, "%.0f%%", it)
            } ?: "Insufficient data"
            val savingsHelp = if (overview.actualSavingsRatePercent == null) {
                "Log settled Personal income in Ledger to calculate savings rate."
            } else {
                "Personal net ÷ settled personal income · Target: ${money.selfAssessment.targetSavingsRatePercent}%."
            }
            val emgTarget = overview.emergencyFundTargetMinor
            val personalCash = overview.personalPrimaryCashMinor
            val emgRatio = if (emgTarget > 0L) (personalCash.toDouble() / emgTarget.toDouble()).toFloat().coerceIn(0f, 1f) else 0f

            CairnCard {
                Text(
                    text = "Personal Financial Health",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text
                )
                CairnSunkenBox {
                    Text(
                        text = "Emergency Runway: $runwayVal",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text
                    )
                    Text(text = runwayHelp, style = MaterialTheme.typography.labelSmall, color = style.text2)
                    if (emgTarget > 0L) {
                        Text(
                            text = "${MoneyCurrencyHelper.formatMinor(personalCash, money.primaryCurrencyCode, money.privacyMasked)} / ${MoneyCurrencyHelper.formatMinor(emgTarget, money.primaryCurrencyCode, money.privacyMasked)} (${money.selfAssessment.emergencyRunwayTargetMonths}m target)",
                            style = MaterialTheme.typography.labelSmall,
                            color = style.text2
                        )
                        CairnProgressTrack(progress = emgRatio, categoryKey = "systems", indicatorColor = pal.ink)
                    }
                }
                CairnSunkenBox {
                    Text(
                        text = "Monthly Savings Rate: $savingsVal",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text
                    )
                    Text(text = savingsHelp, style = MaterialTheme.typography.labelSmall, color = style.text2)
                }
            }
        }

        // 4. Due recurring commitments
        if (dueCommitments.isNotEmpty()) {
            item(key = "money-overview-due-commitments") {
                CairnCard(borderColor = style.warn) {
                    Text(
                        text = "Due Commitments (${dueCommitments.size})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text
                    )
                    dueCommitments.take(4).forEach { cm ->
                        CairnSunkenBox {
                            Text(
                                text = "${cm.title} · ${cm.scope.label}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = style.text
                            )
                            Text(
                                text = "${MoneyCurrencyHelper.formatMinor(cm.amountMinor, cm.currencyCode, money.privacyMasked, showCode = true)} · due ${cm.nextDueDateStr.ifBlank { today }}",
                                style = MaterialTheme.typography.labelSmall,
                                color = style.text2
                            )
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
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
        }

        if (overview.activeWeeklyHoursCommitted > 35) {
            item(key = "money-overview-capacity-warn") {
                CairnSunkenBox(borderColor = style.warn) {
                    Text(
                        text = "Capacity note: Active ventures allocate ${overview.activeWeeklyHoursCommitted}h/week. Pause or trim scope if needed.",
                        style = MaterialTheme.typography.labelSmall,
                        color = style.text
                    )
                }
            }
        }

        // 5. Next useful action
        item(key = "money-overview-next") {
            CairnCard {
                CairnSectionTitle(
                    title = "Next Useful Step",
                    subtitle = "One calm priority based on your current state",
                    categoryKey = "systems",
                    icon = CairnIcons.Coins
                )
                Text(
                    text = overview.nextSuggestedAction,
                    style = MaterialTheme.typography.bodyMedium,
                    color = style.text
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CairnSelectChip(label = "Open Ledger", selected = false, onClick = { viewModel.selectMoneyTab("ledger") })
                    CairnSelectChip(
                        label = "Ventures (${overview.activeVenturesCount}/${overview.maxActiveVentures})",
                        selected = false,
                        onClick = { viewModel.selectMoneyTab("ventures") }
                    )
                    CairnSelectChip(
                        label = "Lessons (${overview.lessonsCompletedCount}/${overview.totalLessonsCount})",
                        selected = false,
                        onClick = { viewModel.selectMoneyTab("learn") }
                    )
                }
            }
        }

        // 6. Programme progress & Life Atlas read-only bridge
        item(key = "money-overview-programme") {
            CairnCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = overview.activeProgrammeTitle,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text,
                        modifier = Modifier.weight(1f)
                    )
                    CairnSelectChip(
                        label = if (overview.hasSelectedProgramme) "Open" else "Choose",
                        selected = false,
                        onClick = { viewModel.selectMoneyTab("programs") }
                    )
                }
                val ratio = if (overview.activeProgrammeTotal > 0) {
                    overview.activeProgrammeDone.toFloat() / overview.activeProgrammeTotal.toFloat()
                } else 0f
                CairnProgressTrack(progress = ratio, categoryKey = "systems", indicatorColor = pal.ink)
                Text(
                    text = "${overview.activeProgrammeDone}/${overview.activeProgrammeTotal} milestones checked.",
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
                        text = "No Money & Assets trackers installed in Life Atlas yet. Existing trackers show here read-only.",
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

        item(key = "money-overview-disclaimer") {
            CairnSunkenBox {
                Text(
                    text = MONEY_NON_ADVISORY_NOTICE,
                    style = MaterialTheme.typography.labelSmall,
                    color = style.text2
                )
            }
        }
    }
}

@Composable
private fun MoneyScopeSummaryTile(
    title: String,
    cashText: String,
    netText: String,
    caption: String,
    modifier: Modifier = Modifier
) {
    val style = LocalSanctuaryStyle.current
    CairnSunkenBox(modifier = modifier) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = style.text2
        )
        Text(
            text = cashText,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = style.text,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = netText,
            style = MaterialTheme.typography.labelSmall,
            color = style.text
        )
        Text(
            text = caption,
            style = MaterialTheme.typography.labelSmall,
            color = style.text2
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MoneyLedgerTab(
    money: MoneyPillarState,
    today: String,
    activeSub: MoneyLedgerSubsection,
    viewModel: SanctuaryViewModel
) {
    val style = LocalSanctuaryStyle.current
    var scopeFilter by remember { mutableStateOf<MoneyFinanceScope?>(null) }

    // Account form state
    var acctName by remember { mutableStateOf("") }
    var acctOpening by remember { mutableStateOf("0") }
    var acctScope by remember { mutableStateOf(MoneyFinanceScope.PERSONAL) }
    var acctKind by remember { mutableStateOf(MoneyAccountKind.BANK) }
    var acctCurrency by remember(money.primaryCurrencyCode) { mutableStateOf(money.primaryCurrencyCode) }
    var acctError by remember { mutableStateOf<String?>(null) }
    var acctFeedback by remember { mutableStateOf<String?>(null) }

    // Transaction form state (supports Add AND Edit!)
    var editingTxId by remember { mutableStateOf<String?>(null) }
    var editingTxDate by remember { mutableStateOf(today) }
    var txAmount by remember { mutableStateOf("") }
    var txCategory by remember { mutableStateOf("") }
    var txNote by remember { mutableStateOf("") }
    var txScope by remember { mutableStateOf(MoneyFinanceScope.PERSONAL) }
    var txDirection by remember { mutableStateOf(MoneyTxDirection.EXPENSE) }
    var txStatus by remember { mutableStateOf(MoneyTxStatus.PAID) }
    var txCurrency by remember { mutableStateOf(money.primaryCurrencyCode) }
    var txAccountId by remember { mutableStateOf<String?>(null) }
    var txToAccountId by remember { mutableStateOf<String?>(null) }
    var txError by remember { mutableStateOf<String?>(null) }
    var txFeedback by remember { mutableStateOf<String?>(null) }

    // Budget form state (EXPLICIT scope & currency — never silently inherits filter)
    var capScope by remember { mutableStateOf(MoneyFinanceScope.PERSONAL) }
    var capCurrency by remember(money.primaryCurrencyCode) { mutableStateOf(money.primaryCurrencyCode) }
    var capCat by remember { mutableStateOf("") }
    var capAmt by remember { mutableStateOf("") }
    var capError by remember { mutableStateOf<String?>(null) }
    var capFeedback by remember { mutableStateOf<String?>(null) }

    // Commitment form state (EXPLICIT scope & currency — never silently inherits filter)
    var commitScope by remember { mutableStateOf(MoneyFinanceScope.PERSONAL) }
    var commitCurrency by remember(money.primaryCurrencyCode) { mutableStateOf(money.primaryCurrencyCode) }
    var commitTitle by remember { mutableStateOf("") }
    var commitAmt by remember { mutableStateOf("") }
    var commitCadence by remember { mutableStateOf("30") }
    var commitError by remember { mutableStateOf<String?>(null) }
    var commitFeedback by remember { mutableStateOf<String?>(null) }

    fun resetTxForm() {
        editingTxId = null
        editingTxDate = today
        txAmount = ""
        txCategory = ""
        txNote = ""
        txAccountId = null
        txToAccountId = null
        txError = null
    }

    fun startEditTx(tx: MoneyTransaction) {
        editingTxId = tx.id
        editingTxDate = tx.dateStr
        txScope = tx.scope
        txDirection = tx.direction
        txStatus = tx.status
        txCurrency = tx.currencyCode
        val factor = MoneyCurrencyHelper.minorFactor(tx.currencyCode).toDouble()
        val minorDigits = MoneyCurrencyHelper.specFor(tx.currencyCode).minorDigits
        txAmount = if (minorDigits == 0) {
            tx.amountMinor.toString()
        } else {
            String.format(Locale.US, "%.${minorDigits}f", tx.amountMinor / factor)
        }
        txCategory = tx.category
        txAccountId = tx.accountId
        txToAccountId = tx.toAccountId
        txNote = tx.note
        txError = null
        txFeedback = null
    }

    val activeAccounts = remember(money.accounts) { money.accounts.filter { !it.archived } }
    val matchingFromAccounts = remember(activeAccounts, txCurrency) {
        activeAccounts.filter { it.currencyCode.equals(txCurrency, ignoreCase = true) }
    }
    val selectedFromAccount = activeAccounts.firstOrNull { it.id == txAccountId }
    val scopeMismatchWarning = selectedFromAccount != null && selectedFromAccount.scope != txScope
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
        when (activeSub) {
            MoneyLedgerSubsection.TRANSACTIONS -> {
                item(key = "ledger-scope-filter") {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Filter History by Scope",
                            style = MaterialTheme.typography.labelSmall,
                            color = style.text2
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            CairnSelectChip(label = "All", selected = scopeFilter == null, onClick = { scopeFilter = null })
                            CairnSelectChip(label = "Personal", selected = scopeFilter == MoneyFinanceScope.PERSONAL, onClick = { scopeFilter = MoneyFinanceScope.PERSONAL })
                            CairnSelectChip(label = "Business", selected = scopeFilter == MoneyFinanceScope.BUSINESS, onClick = { scopeFilter = MoneyFinanceScope.BUSINESS })
                        }
                    }
                }

                item(key = "ledger-add-tx") {
                    CairnCard(borderColor = if (editingTxId != null) style.ember else style.line) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (editingTxId != null) "Edit Transaction" else "Log Transaction",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = style.text,
                                modifier = Modifier.weight(1f)
                            )
                            if (editingTxId != null) {
                                CairnSelectChip(
                                    label = "Cancel",
                                    selected = false,
                                    onClick = { resetTxForm() }
                                )
                            }
                        }

                        Text("Scope (required — explicit)", style = MaterialTheme.typography.labelSmall, color = style.text2)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            MoneyFinanceScope.entries.forEach { sc ->
                                CairnSelectChip(label = sc.label, selected = txScope == sc, onClick = { txScope = sc })
                            }
                        }

                        Text("Type & Status", style = MaterialTheme.typography.labelSmall, color = style.text2)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            MoneyTxDirection.entries.forEach { dir ->
                                CairnSelectChip(
                                    label = dir.label,
                                    selected = txDirection == dir,
                                    onClick = {
                                        txDirection = dir
                                        if (editingTxId == null) {
                                            txStatus = if (dir == MoneyTxDirection.INCOME) MoneyTxStatus.RECEIVED else MoneyTxStatus.PAID
                                        }
                                    }
                                )
                            }
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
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

                        Text("Currency", style = MaterialTheme.typography.labelSmall, color = style.text2)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            MoneyCurrencyHelper.supportedCurrencies.forEach { spec ->
                                CairnSelectChip(
                                    label = spec.code,
                                    selected = txCurrency.equals(spec.code, ignoreCase = true),
                                    onClick = {
                                        txCurrency = spec.code
                                        txAccountId = null
                                        txToAccountId = null
                                    }
                                )
                            }
                        }

                        OutlinedTextField(
                            value = txAmount,
                            onValueChange = {
                                txAmount = it
                                txError = null
                            },
                            label = { Text("Amount ($txCurrency)") },
                            singleLine = true,
                            isError = txError != null,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = txCategory,
                            onValueChange = { txCategory = it },
                            label = { Text("Category (e.g. Groceries, Client Fee)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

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
                        if (scopeMismatchWarning) {
                            CairnSunkenBox(borderColor = style.warn) {
                                Text(
                                    text = "Note: Selected account belongs to ${selectedFromAccount?.scope?.label}, while this entry is ${txScope.label}. Verify before saving.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = style.text
                                )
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
                            label = { Text("Note / Counterparty (optional)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        txError?.let { err ->
                            CairnSunkenBox(borderColor = style.danger) {
                                Text(err, style = MaterialTheme.typography.labelSmall, color = style.danger)
                            }
                        }
                        txFeedback?.let { msg ->
                            CairnSunkenBox(borderColor = style.ok) {
                                Text(msg, style = MaterialTheme.typography.labelSmall, color = style.text)
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (editingTxId != null || txAmount.isNotBlank() || txCategory.isNotBlank() || txNote.isNotBlank()) {
                                CairnSecondaryButton(
                                    onClick = {
                                        resetTxForm()
                                        txFeedback = null
                                    },
                                    modifier = Modifier.weight(0.42f)
                                ) {
                                    Text("Cancel")
                                }
                            }
                            CairnPrimaryButton(
                                onClick = {
                                    val minor = MoneyCurrencyHelper.parseToMinorUnits(txAmount, txCurrency)
                                    if (minor == null || minor <= 0L) {
                                        txError = "Enter a valid positive amount in $txCurrency (for example: 1200 or 45.50)."
                                        txFeedback = null
                                        return@CairnPrimaryButton
                                    }
                                    val resolvedFrom = txAccountId ?: matchingFromAccounts.firstOrNull {
                                        it.scope == txScope
                                    }?.id
                                    val targetId = editingTxId
                                    if (targetId != null) {
                                        viewModel.updateMoneyTransaction(
                                            txId = targetId,
                                            dateStr = editingTxDate,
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
                                        txFeedback = "Updated ${txScope.label} ${txDirection.label} (${MoneyCurrencyHelper.formatMinor(minor, txCurrency, money.privacyMasked, showCode = true)})."
                                    } else {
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
                                        txFeedback = "Saved ${txScope.label} ${txDirection.label} (${MoneyCurrencyHelper.formatMinor(minor, txCurrency, money.privacyMasked, showCode = true)})."
                                    }
                                    resetTxForm()
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    if (editingTxId != null) "Save Changes" else "Save Entry",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                }

                if (visibleTx.isEmpty()) {
                    item(key = "ledger-tx-empty") {
                        CairnSunkenBox {
                            Text(
                                text = if (scopeFilter == null) {
                                    "No transactions recorded yet. Log your first Personal or Business entry above."
                                } else {
                                    "No ${scopeFilter?.label} transactions yet. Switch filter to All or record a new entry above."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = style.text2
                            )
                        }
                    }
                } else {
                    items(visibleTx, key = { it.id }) { tx ->
                        CairnCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                    Text(
                                        "${tx.category} · ${tx.direction.label}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = style.text
                                    )
                                    Text(
                                        "${tx.dateStr} · ${tx.scope.label} · ${tx.status.label}${if (tx.note.isNotBlank()) " · ${tx.note}" else ""}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = style.text2,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    MoneyCurrencyHelper.formatMinor(tx.amountMinor, tx.currencyCode, money.privacyMasked, showCode = true),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = style.text
                                )
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                CairnSelectChip(
                                    label = "Edit",
                                    selected = editingTxId == tx.id,
                                    onClick = { startEditTx(tx) }
                                )
                                if (!tx.status.isSettled && tx.status != MoneyTxStatus.CANCELLED) {
                                    val settleTarget = if (tx.direction == MoneyTxDirection.INCOME) MoneyTxStatus.RECEIVED else MoneyTxStatus.PAID
                                    CairnSelectChip(
                                        label = "Mark ${settleTarget.label}",
                                        selected = false,
                                        onClick = { viewModel.updateMoneyTransactionStatus(tx.id, settleTarget) }
                                    )
                                    CairnSelectChip(
                                        label = "Cancel Entry",
                                        selected = false,
                                        onClick = { viewModel.updateMoneyTransactionStatus(tx.id, MoneyTxStatus.CANCELLED) }
                                    )
                                }
                                CairnSelectChip(
                                    label = "Remove",
                                    selected = false,
                                    onClick = {
                                        if (editingTxId == tx.id) resetTxForm()
                                        viewModel.deleteMoneyTransaction(tx.id)
                                    }
                                )
                            }
                        }
                    }
                }
            }

            MoneyLedgerSubsection.ACCOUNTS -> {
                item(key = "ledger-accounts") {
                    CairnCard {
                        Text(
                            "Accounts & Wallets (${activeAccounts.size})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = style.text
                        )
                        if (activeAccounts.isEmpty()) {
                            Text(
                                "Add your bank, mobile wallet, or cash accounts so balances stay tied to real currencies and scopes.",
                                style = MaterialTheme.typography.bodySmall,
                                color = style.text2
                            )
                        }
                        activeAccounts.forEach { acct ->
                            val bal = MoneyPillarEngine.computeAccountBalanceMinor(acct, money.transactions)
                            CairnSunkenBox {
                                Text(
                                    "${acct.name} · ${acct.scope.label} ${acct.kind.label}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = style.text
                                )
                                Text(
                                    MoneyCurrencyHelper.formatMinor(bal, acct.currencyCode, money.privacyMasked, showCode = true),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = style.text
                                )
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    CairnSelectChip(
                                        label = "Archive",
                                        selected = false,
                                        onClick = { viewModel.archiveMoneyAccount(acct.id) }
                                    )
                                }
                            }
                        }

                        CairnEditorialDivider(modifier = Modifier.padding(vertical = 4.dp))
                        Text("Add Account", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = style.text)
                        OutlinedTextField(
                            value = acctName,
                            onValueChange = { acctName = it; acctError = null },
                            label = { Text("Account name") },
                            singleLine = true,
                            isError = acctError != null,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text("Scope (explicit)", style = MaterialTheme.typography.labelSmall, color = style.text2)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            MoneyFinanceScope.entries.forEach { sc ->
                                CairnSelectChip(label = sc.label, selected = acctScope == sc, onClick = { acctScope = sc })
                            }
                        }
                        Text("Account Type", style = MaterialTheme.typography.labelSmall, color = style.text2)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            MoneyAccountKind.entries.forEach { k ->
                                CairnSelectChip(label = k.label, selected = acctKind == k, onClick = { acctKind = k })
                            }
                        }
                        Text("Currency", style = MaterialTheme.typography.labelSmall, color = style.text2)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            MoneyCurrencyHelper.supportedCurrencies.forEach { spec ->
                                CairnSelectChip(label = spec.code, selected = acctCurrency == spec.code, onClick = { acctCurrency = spec.code })
                            }
                        }
                        OutlinedTextField(
                            value = acctOpening,
                            onValueChange = { acctOpening = it; acctError = null },
                            label = { Text("Opening balance ($acctCurrency)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.fillMaxWidth()
                        )
                        acctError?.let { err ->
                            CairnSunkenBox(borderColor = style.danger) {
                                Text(err, style = MaterialTheme.typography.labelSmall, color = style.danger)
                            }
                        }
                        acctFeedback?.let { msg ->
                            CairnSunkenBox(borderColor = style.ok) {
                                Text(msg, style = MaterialTheme.typography.labelSmall, color = style.text)
                            }
                        }
                        CairnPrimaryButton(
                            onClick = {
                                if (acctName.trim().isEmpty()) {
                                    acctError = "Enter an account name (for example: Checking, Cash Wallet, bKash)."
                                    acctFeedback = null
                                    return@CairnPrimaryButton
                                }
                                val curr = MoneyCurrencyHelper.normalizeCode(acctCurrency)
                                val opening = MoneyCurrencyHelper.parseToMinorUnits(acctOpening.ifBlank { "0" }, curr)
                                if (opening == null) {
                                    acctError = "Enter a valid numeric opening balance (use 0 if starting empty)."
                                    acctFeedback = null
                                    return@CairnPrimaryButton
                                }
                                viewModel.addMoneyAccount(acctName, acctScope, acctKind, curr, opening)
                                acctFeedback = "Saved ${acctScope.label} account '${acctName.trim()}' ($curr)."
                                acctName = ""
                                acctOpening = "0"
                                acctError = null
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Add Account") }
                    }
                }
            }

            MoneyLedgerSubsection.BUDGETS -> {
                item(key = "ledger-budgets") {
                    CairnCard {
                        Text(
                            "Monthly Budget Caps (${budgetRows.size})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = style.text
                        )
                        if (budgetRows.isEmpty()) {
                            Text(
                                "No monthly spending caps set yet. Caps compare settled expenses in the matching scope and currency.",
                                style = MaterialTheme.typography.bodySmall,
                                color = style.text2
                            )
                        }
                        budgetRows.forEach { row ->
                            CairnSunkenBox {
                                Text(
                                    "${row.cap.category} · ${row.cap.scope.label} (${row.cap.currencyCode})",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = style.text
                                )
                                Text(
                                    "${MoneyCurrencyHelper.formatMinor(row.actualSpentMinor, row.cap.currencyCode, money.privacyMasked)} / ${MoneyCurrencyHelper.formatMinor(row.cap.monthlyCapMinor, row.cap.currencyCode, money.privacyMasked, showCode = true)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (row.overBudget) style.danger else style.text2
                                )
                                CairnProgressTrack(
                                    progress = row.ratio.coerceIn(0f, 1f),
                                    categoryKey = if (row.overBudget) "health" else "systems"
                                )
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    CairnSelectChip(
                                        label = "Remove",
                                        selected = false,
                                        onClick = { viewModel.deleteMoneyBudgetCap(row.cap.id) }
                                    )
                                }
                            }
                        }

                        CairnEditorialDivider(modifier = Modifier.padding(vertical = 4.dp))
                        Text("Set Monthly Budget Cap", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = style.text)
                        Text("Scope (explicit — does not inherit filter)", style = MaterialTheme.typography.labelSmall, color = style.text2)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            MoneyFinanceScope.entries.forEach { sc ->
                                CairnSelectChip(label = sc.label, selected = capScope == sc, onClick = { capScope = sc })
                            }
                        }
                        Text("Currency", style = MaterialTheme.typography.labelSmall, color = style.text2)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            MoneyCurrencyHelper.supportedCurrencies.forEach { spec ->
                                CairnSelectChip(label = spec.code, selected = capCurrency == spec.code, onClick = { capCurrency = spec.code })
                            }
                        }
                        OutlinedTextField(
                            value = capCat,
                            onValueChange = { capCat = it; capError = null },
                            label = { Text("Budget category (e.g. Dining, Software)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = capAmt,
                            onValueChange = { capAmt = it; capError = null },
                            label = { Text("Monthly cap ($capCurrency)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.fillMaxWidth()
                        )
                        capError?.let { err ->
                            CairnSunkenBox(borderColor = style.danger) {
                                Text(err, style = MaterialTheme.typography.labelSmall, color = style.danger)
                            }
                        }
                        capFeedback?.let { msg ->
                            CairnSunkenBox(borderColor = style.ok) {
                                Text(msg, style = MaterialTheme.typography.labelSmall, color = style.text)
                            }
                        }
                        CairnPrimaryButton(
                            onClick = {
                                if (capCat.trim().isEmpty()) {
                                    capError = "Enter a category name for this budget cap."
                                    capFeedback = null
                                    return@CairnPrimaryButton
                                }
                                val cap = MoneyCurrencyHelper.parseToMinorUnits(capAmt, capCurrency)
                                if (cap == null || cap <= 0L) {
                                    capError = "Enter a valid positive monthly cap amount in $capCurrency."
                                    capFeedback = null
                                    return@CairnPrimaryButton
                                }
                                viewModel.addMoneyBudgetCap(capScope, capCat, capCurrency, cap)
                                capFeedback = "Saved ${capScope.label} cap for '${capCat.trim()}' (${MoneyCurrencyHelper.formatMinor(cap, capCurrency, money.privacyMasked, showCode = true)})."
                                capCat = ""
                                capAmt = ""
                                capError = null
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Save Budget Cap") }
                    }
                }
            }

            MoneyLedgerSubsection.COMMITMENTS -> {
                item(key = "ledger-commitments") {
                    val activeCommits = money.commitments.filter { it.active }
                    CairnCard {
                        Text(
                            "Recurring Commitments (${activeCommits.size})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = style.text
                        )
                        if (activeCommits.isEmpty()) {
                            Text(
                                "Track recurring bills or retainers so due dates stay visible without auto-charging balances.",
                                style = MaterialTheme.typography.bodySmall,
                                color = style.text2
                            )
                        }
                        activeCommits.forEach { cm ->
                            CairnSunkenBox {
                                Text(
                                    "${cm.title} · ${cm.scope.label}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = style.text
                                )
                                Text(
                                    "${MoneyCurrencyHelper.formatMinor(cm.amountMinor, cm.currencyCode, money.privacyMasked, showCode = true)} · every ${cm.cadenceDays}d · next ${cm.nextDueDateStr.ifBlank { today }}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = style.text2
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    CairnSelectChip(label = "Log Due", selected = false, onClick = { viewModel.logMoneyCommitmentNow(cm.id) })
                                    CairnSelectChip(label = "Pause", selected = false, onClick = { viewModel.deactivateMoneyCommitment(cm.id) })
                                }
                            }
                        }

                        CairnEditorialDivider(modifier = Modifier.padding(vertical = 4.dp))
                        Text("Add Recurring Commitment", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = style.text)
                        Text("Scope (explicit — does not inherit filter)", style = MaterialTheme.typography.labelSmall, color = style.text2)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            MoneyFinanceScope.entries.forEach { sc ->
                                CairnSelectChip(label = sc.label, selected = commitScope == sc, onClick = { commitScope = sc })
                            }
                        }
                        Text("Currency", style = MaterialTheme.typography.labelSmall, color = style.text2)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            MoneyCurrencyHelper.supportedCurrencies.forEach { spec ->
                                CairnSelectChip(label = spec.code, selected = commitCurrency == spec.code, onClick = { commitCurrency = spec.code })
                            }
                        }
                        OutlinedTextField(
                            value = commitTitle,
                            onValueChange = { commitTitle = it; commitError = null },
                            label = { Text("Title (e.g. Rent, Hosting)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = commitAmt,
                            onValueChange = { commitAmt = it; commitError = null },
                            label = { Text("Amount ($commitCurrency)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = commitCadence,
                            onValueChange = { commitCadence = it; commitError = null },
                            label = { Text("Repeat every (days, 1–365)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth()
                        )
                        commitError?.let { err ->
                            CairnSunkenBox(borderColor = style.danger) {
                                Text(err, style = MaterialTheme.typography.labelSmall, color = style.danger)
                            }
                        }
                        commitFeedback?.let { msg ->
                            CairnSunkenBox(borderColor = style.ok) {
                                Text(msg, style = MaterialTheme.typography.labelSmall, color = style.text)
                            }
                        }
                        CairnPrimaryButton(
                            onClick = {
                                if (commitTitle.trim().isEmpty()) {
                                    commitError = "Enter a title for the recurring commitment."
                                    commitFeedback = null
                                    return@CairnPrimaryButton
                                }
                                val amt = MoneyCurrencyHelper.parseToMinorUnits(commitAmt, commitCurrency)
                                if (amt == null || amt <= 0L) {
                                    commitError = "Enter a valid positive amount in $commitCurrency."
                                    commitFeedback = null
                                    return@CairnPrimaryButton
                                }
                                val days = commitCadence.toIntOrNull()
                                if (days == null || days !in 1..365) {
                                    commitError = "Enter a cadence between 1 and 365 days."
                                    commitFeedback = null
                                    return@CairnPrimaryButton
                                }
                                viewModel.addMoneyCommitment(commitTitle, commitScope, amt, commitCurrency, days, today, "Bills", true)
                                commitFeedback = "Saved ${commitScope.label} commitment '${commitTitle.trim()}' (${MoneyCurrencyHelper.formatMinor(amt, commitCurrency, money.privacyMasked, showCode = true)} every ${days}d)."
                                commitTitle = ""
                                commitAmt = ""
                                commitError = null
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Add Recurring Commitment") }
                    }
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
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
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
