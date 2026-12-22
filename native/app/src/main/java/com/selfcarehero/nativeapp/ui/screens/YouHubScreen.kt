package com.selfcarehero.nativeapp.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.selfcarehero.nativeapp.domain.DateTimeUtils
import com.selfcarehero.nativeapp.domain.MoneyCurrencyHelper
import com.selfcarehero.nativeapp.domain.MoneyFinanceScope
import com.selfcarehero.nativeapp.domain.MoneyPillarEngine
import com.selfcarehero.nativeapp.domain.PersonalDevelopmentEcosystemEngine
import com.selfcarehero.nativeapp.domain.SeedDataFactory
import com.selfcarehero.nativeapp.ui.GrowthHub
import com.selfcarehero.nativeapp.ui.SanctuaryRoute
import com.selfcarehero.nativeapp.ui.SanctuaryViewModel
import com.selfcarehero.nativeapp.ui.components.CairnCard
import com.selfcarehero.nativeapp.ui.components.CairnIcons
import com.selfcarehero.nativeapp.ui.components.CairnPrimaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSecondaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSectionTitle
import com.selfcarehero.nativeapp.ui.components.CairnStatPill
import com.selfcarehero.nativeapp.ui.components.CairnSunkenBox
import com.selfcarehero.nativeapp.ui.components.CairnTagBadge
import com.selfcarehero.nativeapp.ui.openMoneyPillar
import com.selfcarehero.nativeapp.ui.theme.LocalSanctuaryStyle
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun YouHubScreen(
    viewModel: SanctuaryViewModel,
    onNavigate: (SanctuaryRoute) -> Unit,
    onNavigateGrowth: (GrowthHub) -> Unit
) {
    val style = LocalSanctuaryStyle.current
    val appState by viewModel.appState.collectAsState()
    val today = remember(appState.lastVisitDate) { DateTimeUtils.todayStr() }
    val monthPrefix = remember(today) { today.take(7) }

    val money = remember(appState.moneyPillar) { MoneyPillarEngine.sanitizeState(appState.moneyPillar) }
    val moneyOverview = remember(appState, today) { MoneyPillarEngine.buildOverviewSummary(appState, today) }
    val personalCash = remember(money, monthPrefix) {
        MoneyPillarEngine.computeLedgerSummariesByCurrency(money, MoneyFinanceScope.PERSONAL, monthPrefix)
            .firstOrNull { it.currencyCode == money.primaryCurrencyCode }?.liquidCashMinor ?: 0L
    }
    val businessCash = remember(money, monthPrefix) {
        MoneyPillarEngine.computeLedgerSummariesByCurrency(money, MoneyFinanceScope.BUSINESS, monthPrefix)
            .firstOrNull { it.currencyCode == money.primaryCurrencyCode }?.liquidCashMinor ?: 0L
    }

    val ecoSummary = remember(appState, today) {
        PersonalDevelopmentEcosystemEngine.computeEcosystemSummary(appState, today)
    }
    val scenariosDone = ecoSummary.completedScenariosCount
    val appliedCount = ecoSummary.totalAppliedChallenges
    val hasFaithPack = remember(appState.nodes) { appState.nodes.any { it.id == "faith" } }
    val hasMedReminder = remember(appState.rm) { appState.rm.any { it.id == "r_meds" } }

    val systemsPal = style.categoryPalette("systems")

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        // Profile / Overview KPIs
        item(key = "you-kpis") {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CairnStatPill(
                    label = "Scenarios",
                    value = "$scenariosDone",
                    categoryKey = "learning",
                    icon = CairnIcons.Brain,
                    modifier = Modifier.weight(1f)
                )
                CairnStatPill(
                    label = "Real-World",
                    value = "$appliedCount",
                    categoryKey = "health",
                    icon = CairnIcons.Award,
                    modifier = Modifier.weight(1f)
                )
                CairnStatPill(
                    label = "Runway",
                    value = moneyOverview.runwayMonthsEstimate?.let { String.format(Locale.US, "%.1fm", it) } ?: "—",
                    categoryKey = "systems",
                    icon = CairnIcons.TrendingUp,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Money & Venture Pillar Entry Card (strictly separated Personal vs Business)
        item(key = "you-money-card") {
            CairnCard(borderColor = systemsPal.border) {
                CairnSectionTitle(
                    title = "Money & Venture Pillar",
                    subtitle = "Personal runway, business ledger, ventures & literacy",
                    categoryKey = "systems",
                    icon = CairnIcons.Coins
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text("Personal Cash", style = MaterialTheme.typography.labelSmall, color = style.text2)
                        Text(
                            text = MoneyCurrencyHelper.formatMinor(personalCash, money.primaryCurrencyCode, masked = money.privacyMasked),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = style.text
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("Business Cash (separate)", style = MaterialTheme.typography.labelSmall, color = style.text2)
                        Text(
                            text = MoneyCurrencyHelper.formatMinor(businessCash, money.primaryCurrencyCode, masked = money.privacyMasked),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = style.text2
                        )
                    }
                }
                CairnSunkenBox {
                    Text(
                        text = "Personal runway & savings rate exclude Business cash. Pathway: ${moneyOverview.activeProgrammeTitle}.",
                        style = MaterialTheme.typography.labelSmall,
                        color = style.text2
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CairnPrimaryButton(
                        onClick = { viewModel.openMoneyPillar(tab = "overview") },
                        modifier = Modifier.weight(1f)
                    ) { Text("Open Money") }
                    CairnSecondaryButton(
                        onClick = { viewModel.openMoneyPillar(tab = "ledger") },
                        modifier = Modifier.weight(1f)
                    ) { Text("Ledger") }
                }
            }
        }

        // Growth & Direction
        item(key = "you-direction-heading") {
            Text(
                text = "Life Domains & Direction",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = style.text,
                modifier = Modifier
                    .padding(top = 4.dp)
                    .semantics { heading() }
            )
        }

        item(key = "you-direction-list") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                YouDestinationRow(
                    title = "16 Whole-Life Domains",
                    subtitle = "Balance health, relationships, work, money, meaning & craft",
                    badge = "Atlas",
                    icon = CairnIcons.Compass,
                    categoryKey = "systems",
                    onClick = { onNavigateGrowth(GrowthHub.DOMAINS) }
                )
                YouDestinationRow(
                    title = "Insights & Adherence",
                    subtitle = "Long-term trends, completion balance & streaks",
                    badge = "Analytics",
                    icon = CairnIcons.BarChart3,
                    categoryKey = "learning",
                    onClick = { onNavigate(SanctuaryRoute.INSIGHTS) }
                )
                YouDestinationRow(
                    title = "Body, Virtues & Progression",
                    subtitle = "Calisthenics, Franklin virtues, compounding & transformation lab",
                    badge = "Growth",
                    icon = CairnIcons.Target,
                    categoryKey = "health",
                    onClick = { onNavigateGrowth(GrowthHub.BODY) }
                )
            }
        }

        // Quick Tools & Settings
        item(key = "you-tools-heading") {
            Text(
                text = "Tools, Security & Preferences",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = style.text,
                modifier = Modifier
                    .padding(top = 4.dp)
                    .semantics { heading() }
            )
        }

        item(key = "you-tools-list") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                YouDestinationRow(
                    title = "Settings, Privacy & Backups",
                    subtitle = "Themes, PIN/biometric lock, encrypted backups & exports",
                    badge = if (appState.pinLockEnabled) "Locked" else "Open",
                    icon = CairnIcons.Settings,
                    categoryKey = "rest",
                    onClick = { onNavigate(SanctuaryRoute.SETTINGS) }
                )
                YouDestinationRow(
                    title = "Alarms & Reminders",
                    subtitle = "Manage notifications, multi-day alarms & reliability health",
                    badge = "${appState.rm.count { it.active == true }} active",
                    icon = CairnIcons.Clock,
                    categoryKey = "joy",
                    onClick = { onNavigate(SanctuaryRoute.REMINDERS) }
                )
                YouDestinationRow(
                    title = "AI Co-Pilot & Plugins",
                    subtitle = "Optional assistant modes & declarative offline extensions",
                    badge = "Optional",
                    icon = CairnIcons.Sparkles,
                    categoryKey = "deep-work",
                    onClick = { onNavigate(SanctuaryRoute.AI_HUB) }
                )
            }
        }

        // Optional Starter Templates (explicit opt-in — never forced on first launch)
        item(key = "you-optional-templates") {
            CairnCard {
                Text(
                    text = "Optional Starter Templates",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text
                )
                Text(
                    text = "New profiles start neutral. Add optional habits or reminders only if they fit your life.",
                    style = MaterialTheme.typography.labelSmall,
                    color = style.text2
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CairnSecondaryButton(
                        enabled = !hasFaithPack,
                        onClick = {
                            viewModel.updateState(rescheduleAlarms = true) { s ->
                                val existingNodeIds = s.nodes.map { it.id }.toSet()
                                val extraNodes = SeedDataFactory.optionalFaithNodes().filterNot { it.id in existingNodeIds }
                                val existingAlertIds = s.rm.map { it.id }.toSet()
                                val extraAlerts = SeedDataFactory.optionalFaithAlerts().filterNot { it.id in existingAlertIds }
                                s.copy(
                                    nodes = s.nodes + extraNodes,
                                    rm = s.rm + extraAlerts
                                )
                            }
                        }
                    ) {
                        Text(if (hasFaithPack) "Faith pack added" else "+ Faith & Prayer")
                    }
                    CairnSecondaryButton(
                        enabled = !hasMedReminder,
                        onClick = {
                            viewModel.updateState(rescheduleAlarms = true) { s ->
                                val existingAlertIds = s.rm.map { it.id }.toSet()
                                val extraAlerts = SeedDataFactory.optionalMedicationAlerts().filterNot { it.id in existingAlertIds }
                                s.copy(rm = s.rm + extraAlerts)
                            }
                        }
                    ) {
                        Text(if (hasMedReminder) "Medication added" else "+ Medication Reminder")
                    }
                }
            }
        }
    }
}

@Composable
private fun YouDestinationRow(
    title: String,
    subtitle: String,
    badge: String,
    icon: ImageVector,
    categoryKey: String,
    onClick: () -> Unit
) {
    val style = LocalSanctuaryStyle.current
    val pal = style.categoryPalette(categoryKey)
    Surface(
        shape = RoundedCornerShape(style.controlCorner),
        color = style.surface,
        border = BorderStroke(1.dp, style.line),
        tonalElevation = 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .clickable(role = Role.Button, onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = pal.ink,
                modifier = Modifier.size(22.dp)
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = style.text2,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            CairnTagBadge(text = badge, tint = pal.ink, background = pal.soft, border = pal.border)
        }
    }
}
