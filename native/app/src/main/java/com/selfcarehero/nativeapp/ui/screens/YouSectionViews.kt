package com.selfcarehero.nativeapp.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.selfcarehero.nativeapp.domain.MoneyCurrencyHelper
import com.selfcarehero.nativeapp.domain.PrivacyRedactedHomeSummary
import com.selfcarehero.nativeapp.domain.YouSection
import com.selfcarehero.nativeapp.domain.YouWorkspaceSnapshot
import com.selfcarehero.nativeapp.ui.GrowthHub
import com.selfcarehero.nativeapp.ui.SanctuaryRoute
import com.selfcarehero.nativeapp.ui.components.CairnCard
import com.selfcarehero.nativeapp.ui.components.CairnEditorialDivider
import com.selfcarehero.nativeapp.ui.components.CairnIcons
import com.selfcarehero.nativeapp.ui.components.CairnPrimaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSecondaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSectionTitle
import com.selfcarehero.nativeapp.ui.components.CairnStatPill
import com.selfcarehero.nativeapp.ui.components.CairnSunkenBox
import com.selfcarehero.nativeapp.ui.components.CairnTagBadge
import com.selfcarehero.nativeapp.ui.theme.LocalSanctuaryStyle
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
fun LazyListScope.youOverviewSection(
    snapshot: YouWorkspaceSnapshot,
    journalSummary: PrivacyRedactedHomeSummary,
    isJournalLocked: Boolean,
    isReviewsLocked: Boolean,
    onLockNow: () -> Unit,
    onSelectSection: (YouSection) -> Unit,
    onOpenMoneyTab: (String) -> Unit,
    onOpenPersonalDev: () -> Unit,
    onNavigate: (SanctuaryRoute) -> Unit,
    onNavigateGrowth: (GrowthHub) -> Unit
) {
    val money = snapshot.moneyOverview
    val dev = snapshot.development

    // Compact top KPIs (non-redundant overview)
    item(key = "you_overview_kpis") {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CairnStatPill(
                label = "Domains",
                value = "${dev.wholeLife.domains.size}",
                categoryKey = "systems",
                icon = CairnIcons.Compass,
                modifier = Modifier.weight(1f)
            )
            CairnStatPill(
                label = "Scenarios",
                value = "${dev.ecoSummary.completedScenariosCount}",
                categoryKey = "learning",
                icon = CairnIcons.Brain,
                modifier = Modifier.weight(1f)
            )
            CairnStatPill(
                label = "Runway",
                value = money.runwayMonthsEstimate?.let { String.format(Locale.US, "%.1fm", it) } ?: "—",
                categoryKey = "systems",
                icon = CairnIcons.TrendingUp,
                modifier = Modifier.weight(1f)
            )
        }
    }

    // C. Money & Venture Pillar — prominent card preserving exact test-contract heading
    item(key = "you_overview_money") {
        val style = LocalSanctuaryStyle.current
        val systemsPal = style.categoryPalette("systems")
        CairnCard(borderColor = systemsPal.border) {
            CairnSectionTitle(
                title = "Money & Venture Pillar",
                subtitle = "Personal runway, business ledger, ventures & literacy",
                categoryKey = "systems",
                icon = CairnIcons.Coins
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Personal Cash", style = MaterialTheme.typography.labelSmall, color = style.text2)
                    Text(
                        text = MoneyCurrencyHelper.formatMinor(money.personalPrimaryCashMinor, snapshot.moneyCurrencyCode, masked = snapshot.moneyPrivacyMasked),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text
                    )
                }
                Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                    Text("Business Cash (separate)", style = MaterialTheme.typography.labelSmall, color = style.text2)
                    Text(
                        text = MoneyCurrencyHelper.formatMinor(money.businessPrimaryCashMinor, snapshot.moneyCurrencyCode, masked = snapshot.moneyPrivacyMasked),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text2
                    )
                }
            }
            CairnSunkenBox {
                Text(
                    text = "Personal runway & savings rate exclude Business cash.${snapshot.profile.selectedMoneyProgrammeTitle?.let { " Pathway: $it." } ?: " No active programme selected."}",
                    style = MaterialTheme.typography.labelSmall,
                    color = style.text2
                )
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CairnPrimaryButton(onClick = { onOpenMoneyTab("overview") }) {
                    Text("Open Money")
                }
                CairnSecondaryButton(onClick = { onOpenMoneyTab("ledger") }) {
                    Text("Ledger")
                }
                CairnSecondaryButton(onClick = { onSelectSection(YouSection.MONEY) }) {
                    Text("All Money Areas")
                }
            }
        }
    }

    // Personal spaces: Profile, Development, Body (distinct from configuration)
    item(key = "you_overview_personal_heading") {
        YouAreaHeading(
            title = "Personal Direction & Practice",
            subtitle = "Profile, self-understanding, development & body practices"
        )
    }

    item(key = "you_overview_personal_cards") {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            YouSectionRow(
                title = "My Profile & Preferences",
                subtitle = "${snapshot.profile.displayName} · ${snapshot.profile.activeGoalsCount} active goal(s) · optional templates",
                badge = "Profile",
                icon = CairnIcons.User,
                categoryKey = "rest",
                onClick = { onSelectSection(YouSection.PROFILE) }
            )
            YouSectionRow(
                title = "Whole-Life Domains & Self-Understanding",
                subtitle = "${dev.wholeLife.domains.size} domains · Personal Development overview, self-assessments & insights",
                badge = "${dev.wholeLife.completedLessonsCount}/${dev.wholeLife.totalLessonsCount}",
                icon = CairnIcons.Compass,
                categoryKey = "learning",
                onClick = { onSelectSection(YouSection.DEVELOPMENT) }
            )
            YouSectionRow(
                title = "Body, Virtues & Personal Practices",
                subtitle = "${snapshot.body.workoutSessionsCount} workouts · Focus virtue: ${snapshot.body.activeVirtueLabel}",
                badge = "Practice",
                icon = CairnIcons.Activity,
                categoryKey = "health",
                onClick = { onSelectSection(YouSection.BODY) }
            )
            YouSectionRow(
                title = "Insights & Analytics",
                subtitle = "Long-term trends, completion balance & streaks",
                badge = "Analytics",
                icon = CairnIcons.BarChart3,
                categoryKey = "learning",
                onClick = { onNavigate(SanctuaryRoute.INSIGHTS) }
            )
            YouSectionRow(
                title = "Life Atlas",
                subtitle = "Track habits, vitals, gear & 12 life realms",
                badge = "Atlas",
                icon = CairnIcons.Layers,
                categoryKey = "systems",
                onClick = { onNavigateGrowth(GrowthHub.LIFE_ATLAS) }
            )
            YouSectionRow(
                title = "Plugins & Builder",
                subtitle = "Offline declarative extensions, triggers & visual builder",
                badge = "Offline",
                icon = CairnIcons.Wrench,
                categoryKey = "systems",
                onClick = { onNavigate(SanctuaryRoute.PLUGINS) }
            )
        }
    }

    // Privacy-redacted Reflect & Journal card (strictly hides prose, tags, moods & counts when locked)
    item(key = "you_overview_reflect_journal") {
        YouReflectJournalCard(
            journalSummary = journalSummary,
            isJournalLocked = isJournalLocked,
            isReviewsLocked = isReviewsLocked,
            pinLockEnabled = snapshot.settings.pinLockEnabled,
            isUnlocked = snapshot.settings.isUnlocked,
            weeklyReviewsCount = snapshot.development.safeWeeklyReviewsCount,
            onOpenReflect = { onNavigate(SanctuaryRoute.REFLECT) },
            onLockNow = onLockNow
        )
    }

    // Distinct navigational & visual boundary for Application Settings
    item(key = "you_overview_settings_boundary") {
        val style = LocalSanctuaryStyle.current
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            CairnEditorialDivider()
            CairnCard(borderColor = style.lineStrong) {
                CairnSectionTitle(
                    title = "Application Settings",
                    subtitle = "Configuration kept separate from personal development",
                    categoryKey = "rest",
                    icon = CairnIcons.Settings,
                    badgeText = if (snapshot.settings.pinLockEnabled) "App Lock ON" else "Config"
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CairnPrimaryButton(onClick = { onSelectSection(YouSection.SETTINGS) }) {
                        Text("Open Configuration")
                    }
                    CairnSecondaryButton(onClick = { onNavigate(SanctuaryRoute.SETTINGS) }) {
                        Text("Security & Backup")
                    }
                    CairnSecondaryButton(onClick = { onNavigate(SanctuaryRoute.REMINDERS) }) {
                        Text("Reminders (${snapshot.settings.activeRemindersCount})")
                    }
                    CairnSecondaryButton(onClick = { onNavigate(SanctuaryRoute.PLUGINS) }) {
                        Text("Plugins & Builder")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
fun LazyListScope.youProfileSection(
    snapshot: YouWorkspaceSnapshot,
    journalSummary: PrivacyRedactedHomeSummary,
    isJournalLocked: Boolean,
    isReviewsLocked: Boolean,
    onLockNow: () -> Unit,
    templateFeedback: String?,
    onAddFaithTemplate: () -> Unit,
    onAddMedTemplate: () -> Unit,
    onOpenPersonalDev: () -> Unit,
    onNavigate: (SanctuaryRoute) -> Unit,
    onNavigateGrowth: (GrowthHub) -> Unit
) {
    val profile = snapshot.profile

    item(key = "you_profile_details") {
        val style = LocalSanctuaryStyle.current
        CairnCard(borderColor = style.lineStrong) {
            CairnSectionTitle(
                title = "My Profile",
                subtitle = "Persisted profile settings and selections only",
                categoryKey = "rest",
                icon = CairnIcons.User
            )
            CairnSunkenBox {
                YouKeyValueRow("Display Name", profile.displayName)
                YouKeyValueRow("Active Goals & Priorities", "${profile.activeGoalsCount} open")
                YouKeyValueRow("Appearance", "${profile.stylePresetLabel} · ${profile.darkModeLabel}")
                YouKeyValueRow("Energy & Pace", buildString {
                    append(if (profile.lowEnergyMode) "Low-energy ON" else "Standard energy")
                    if (profile.mvdModeEnabled) append(" · MVD ON")
                })
                YouKeyValueRow("Quiet Hours", profile.quietHoursLabel)
                YouKeyValueRow(
                    "Selected Money Pathway",
                    profile.selectedMoneyProgrammeTitle ?: "None selected"
                )
            }
            if (profile.preferredPersonalDevDomains.isNotEmpty()) {
                Text(
                    text = "Preferred Personal Development Domains",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    profile.preferredPersonalDevDomains.forEach { dom ->
                        CairnTagBadge(text = dom)
                    }
                }
            }
            Text(
                text = "Honesty note: No personality traits, behavioural observations, or identity labels are inferred or fabricated here.",
                style = MaterialTheme.typography.labelSmall,
                color = style.text2
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CairnSecondaryButton(onClick = onOpenPersonalDev) {
                    Text("Edit Preferred Domains")
                }
                CairnSecondaryButton(onClick = { onNavigate(SanctuaryRoute.SETTINGS) }) {
                    Text("Edit Preferences")
                }
            }
        }
    }

    // Explicitly opt-in starter templates (never auto-activated)
    item(key = "you_profile_templates") {
        val style = LocalSanctuaryStyle.current
        CairnCard(borderColor = style.line) {
            Text(
                text = "Optional Starter Templates",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = style.text
            )
            Text(
                text = "New profiles start neutral. Add optional habits or reminders only if they fit your life — adding them never duplicates existing records.",
                style = MaterialTheme.typography.labelSmall,
                color = style.text2
            )
            if (!templateFeedback.isNullOrBlank()) {
                CairnSunkenBox(borderColor = style.categoryPalette("health").border) {
                    Text(
                        text = templateFeedback,
                        style = MaterialTheme.typography.labelSmall,
                        color = style.text
                    )
                }
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CairnSecondaryButton(
                    enabled = !snapshot.templates.hasFaithPack,
                    onClick = onAddFaithTemplate
                ) {
                    Text(if (snapshot.templates.hasFaithPack) "Faith pack added" else "+ Faith & Prayer")
                }
                CairnSecondaryButton(
                    enabled = !snapshot.templates.hasMedReminder,
                    onClick = onAddMedTemplate
                ) {
                    Text(if (snapshot.templates.hasMedReminder) "Medication added" else "+ Medication Reminder")
                }
            }
        }
    }

    item(key = "you_profile_reflect_journal") {
        YouReflectJournalCard(
            journalSummary = journalSummary,
            isJournalLocked = isJournalLocked,
            isReviewsLocked = isReviewsLocked,
            pinLockEnabled = snapshot.settings.pinLockEnabled,
            isUnlocked = snapshot.settings.isUnlocked,
            weeklyReviewsCount = snapshot.development.safeWeeklyReviewsCount,
            onOpenReflect = { onNavigate(SanctuaryRoute.REFLECT) },
            onLockNow = onLockNow
        )
    }

    item(key = "you_profile_quick_spaces") {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            YouSectionRow(
                title = "Life Atlas",
                subtitle = "12 life realms, maintenance cadences & personal tracking",
                badge = "Atlas",
                icon = CairnIcons.Layers,
                categoryKey = "systems",
                onClick = { onNavigateGrowth(GrowthHub.LIFE_ATLAS) }
            )
            YouSectionRow(
                title = "Plugins & Builder",
                subtitle = "Unified offline extension manager & visual drag-and-drop builder",
                badge = "Offline",
                icon = CairnIcons.Wrench,
                categoryKey = "systems",
                onClick = { onNavigate(SanctuaryRoute.PLUGINS) }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
fun LazyListScope.youDevelopmentSection(
    snapshot: YouWorkspaceSnapshot,
    onOpenPersonalDev: () -> Unit,
    onOpenMoneyTab: (String) -> Unit,
    onNavigate: (SanctuaryRoute) -> Unit,
    onNavigateGrowth: (GrowthHub) -> Unit
) {
    val dev = snapshot.development
    val wl = dev.wholeLife
    val eco = dev.ecoSummary

    item(key = "you_dev_honesty") {
        val style = LocalSanctuaryStyle.current
        CairnSunkenBox(borderColor = style.lineStrong) {
            Text(
                text = "Evidence honesty: Self-reported assessments reflect your current confidence, not observed ability. Completed exercises, scenarios, and applied real-world logs are tracked separately.",
                style = MaterialTheme.typography.labelSmall,
                color = style.text2
            )
        }
    }

    item(key = "you_dev_destinations") {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            YouSectionRow(
                title = "Whole-Life Domains (${wl.domains.size})",
                subtitle = "${wl.completedLessonsCount}/${wl.totalLessonsCount} lessons · ${wl.masteredExercisesCount} exercises passed · avg evidence ${wl.avgEvidenceIndexPct}%",
                badge = "Domains",
                icon = CairnIcons.Compass,
                categoryKey = "systems",
                onClick = { onNavigateGrowth(GrowthHub.DOMAINS) }
            )
            YouSectionRow(
                title = "Personal Development Overview",
                subtitle = "${eco.completedLessonsCount}/${eco.totalLessonsCount} lessons · ${eco.completedScenariosCount} scenarios · ${eco.totalAppliedChallenges} real-world logs",
                badge = "Curriculum",
                icon = CairnIcons.Brain,
                categoryKey = "learning",
                onClick = onOpenPersonalDev
            )
            YouSectionRow(
                title = "Insights & Analytics",
                subtitle = "Long-term trends, adherence patterns & completion balance",
                badge = "Analytics",
                icon = CairnIcons.BarChart3,
                categoryKey = "learning",
                onClick = { onNavigate(SanctuaryRoute.INSIGHTS) }
            )
            YouSectionRow(
                title = "Roadmap & Long-Term Progression",
                subtitle = "Goals, progression lab & compounding habits",
                badge = "Progression",
                icon = CairnIcons.TrendingUp,
                categoryKey = "deep-work",
                onClick = { onNavigateGrowth(GrowthHub.ROADMAP) }
            )
            YouSectionRow(
                title = "Weekly & Monthly Reviews",
                subtitle = if (dev.isReviewsLocked) {
                    "Locked behind App Lock — open Reflect to unlock"
                } else {
                    "${dev.safeWeeklyReviewsCount ?: 0} saved review(s) inside Reflect"
                },
                badge = if (dev.isReviewsLocked) "Locked" else "Reviews",
                icon = if (dev.isReviewsLocked) CairnIcons.Lock else CairnIcons.CheckCircle2,
                categoryKey = "rest",
                onClick = { onNavigate(SanctuaryRoute.REFLECT) }
            )
        }
    }

    item(key = "you_dev_self_assessment") {
        val style = LocalSanctuaryStyle.current
        CairnCard(borderColor = style.line) {
            CairnSectionTitle(
                title = "Existing Self-Assessments",
                subtitle = "Self-reported confidence only (not observed ability)",
                categoryKey = "systems",
                icon = CairnIcons.Target,
                badgeText = "Self-report"
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CairnTagBadge(text = "Money Awareness: ${dev.moneySelfReportAwareness}/5")
                CairnTagBadge(text = "Budgeting Confidence: ${dev.moneySelfReportBudgeting}/5")
                CairnTagBadge(text = "Earning Clarity: ${dev.moneySelfReportEarning}/5")
                CairnTagBadge(text = "Risk Awareness: ${dev.moneySelfReportRisk}/5")
            }
            CairnSecondaryButton(onClick = { onOpenMoneyTab("tools") }) {
                Text("Update Money Self-Assessment")
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
fun LazyListScope.youMoneySection(
    snapshot: YouWorkspaceSnapshot,
    onOpenMoneyTab: (String) -> Unit
) {
    val money = snapshot.moneyOverview
    val curr = snapshot.moneyCurrencyCode
    val masked = snapshot.moneyPrivacyMasked

    item(key = "you_money_summary") {
        val style = LocalSanctuaryStyle.current
        val systemsPal = style.categoryPalette("systems")
        CairnCard(borderColor = systemsPal.border) {
            CairnSectionTitle(
                title = "Money & Venture Pillar",
                subtitle = "All financial records remain owned exclusively by Money",
                categoryKey = "systems",
                icon = CairnIcons.Coins
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CairnSunkenBox(modifier = Modifier.weight(1f), fillMaxWidth = false) {
                    Text("Personal Cash", style = MaterialTheme.typography.labelSmall, color = style.text2)
                    Text(
                        text = MoneyCurrencyHelper.formatMinor(money.personalPrimaryCashMinor, curr, masked = masked),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text
                    )
                    Text(
                        text = "Runway: ${money.runwayMonthsEstimate?.let { String.format(Locale.US, "%.1f mo", it) } ?: "—"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = style.text2
                    )
                }
                CairnSunkenBox(modifier = Modifier.weight(1f), fillMaxWidth = false) {
                    Text("Business Cash (separate)", style = MaterialTheme.typography.labelSmall, color = style.text2)
                    Text(
                        text = MoneyCurrencyHelper.formatMinor(money.businessPrimaryCashMinor, curr, masked = masked),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text2
                    )
                    Text(
                        text = "Net: ${MoneyCurrencyHelper.formatMinor(money.businessPrimaryNetMinor, curr, masked = masked)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = style.text2
                    )
                }
            }
            Text(
                text = "Personal runway and savings rate strictly exclude Business cash and Business transactions.",
                style = MaterialTheme.typography.labelSmall,
                color = style.text2
            )
        }
    }

    item(key = "you_money_destinations") {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            YouSectionRow(
                title = "Personal & Business Overview",
                subtitle = "Cash buffers, runway, savings rate & next suggested step",
                badge = "Overview",
                icon = CairnIcons.Coins,
                categoryKey = "systems",
                onClick = { onOpenMoneyTab("overview") }
            )
            YouSectionRow(
                title = "Financial Ledger",
                subtitle = "Track personal and business transactions separately",
                badge = "Ledger",
                icon = CairnIcons.Database,
                categoryKey = "systems",
                onClick = { onOpenMoneyTab("ledger") }
            )
            YouSectionRow(
                title = "Income, Leads & Ventures",
                subtitle = "${money.activeVenturesCount}/${money.maxActiveVentures} active ventures · ${money.openLeadsCount} open lead(s) · ${money.dueCommitmentsCount} due commitment(s)",
                badge = "Ventures",
                icon = CairnIcons.TrendingUp,
                categoryKey = "deep-work",
                onClick = { onOpenMoneyTab("ventures") }
            )
            YouSectionRow(
                title = "Financial Literacy Curriculum",
                subtitle = "${money.lessonsCompletedCount}/${money.totalLessonsCount} literacy lessons completed",
                badge = "Learn",
                icon = CairnIcons.BookOpen,
                categoryKey = "learning",
                onClick = { onOpenMoneyTab("learn") }
            )
            YouSectionRow(
                title = "Programmes & Long-Term Planning",
                subtitle = snapshot.profile.selectedMoneyProgrammeTitle ?: "No active programme selected",
                badge = "Programs",
                icon = CairnIcons.Target,
                categoryKey = "systems",
                onClick = { onOpenMoneyTab("programs") }
            )
            YouSectionRow(
                title = "Models & Financial Tools",
                subtitle = "Mental models, calculators & self-assessment",
                badge = "Tools",
                icon = CairnIcons.Wrench,
                categoryKey = "rest",
                onClick = { onOpenMoneyTab("tools") }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
fun LazyListScope.youBodySection(
    snapshot: YouWorkspaceSnapshot,
    onNavigateGrowth: (GrowthHub) -> Unit
) {
    val body = snapshot.body
    item(key = "you_body_destinations") {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            YouSectionRow(
                title = "Body & Calisthenics",
                subtitle = "${body.workoutSessionsCount} logged session(s) · ${body.workoutTemplatesCount} workout template(s)",
                badge = "Body",
                icon = CairnIcons.Activity,
                categoryKey = "health",
                onClick = { onNavigateGrowth(GrowthHub.BODY) }
            )
            YouSectionRow(
                title = "Franklin Virtues",
                subtitle = "Weekly focus: ${body.activeVirtueLabel} · ${body.weeklyMatrix.adherencePct}% adherence this week",
                badge = "${body.weeklyMatrix.adherencePct}%",
                icon = CairnIcons.Heart,
                categoryKey = "rest",
                onClick = { onNavigateGrowth(GrowthHub.VIRTUES) }
            )
            YouSectionRow(
                title = "Progression Lab",
                subtitle = "Structured practice ladders & measurable reps",
                badge = "Lab",
                icon = CairnIcons.Target,
                categoryKey = "body",
                onClick = { onNavigateGrowth(GrowthHub.LAB) }
            )
            YouSectionRow(
                title = "Compounding & Habits",
                subtitle = "Long-horizon consistency trajectories",
                badge = "Growth",
                icon = CairnIcons.TrendingUp,
                categoryKey = "learning",
                onClick = { onNavigateGrowth(GrowthHub.COMPOUNDING) }
            )
            YouSectionRow(
                title = "Transformation Studio",
                subtitle = "${body.transformationCyclesCount} transformation cycle(s) saved",
                badge = "Studio",
                icon = CairnIcons.Sparkles,
                categoryKey = "joy",
                onClick = { onNavigateGrowth(GrowthHub.STUDIO) }
            )
            YouSectionRow(
                title = "Life Systems",
                subtitle = "Repeatable personal routines & operating systems",
                badge = "Systems",
                icon = CairnIcons.Layers,
                categoryKey = "systems",
                onClick = { onNavigateGrowth(GrowthHub.SYSTEMS) }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
fun LazyListScope.youSettingsSection(
    snapshot: YouWorkspaceSnapshot,
    onLockNow: () -> Unit,
    onNavigate: (SanctuaryRoute) -> Unit
) {
    val cfg = snapshot.settings

    item(key = "you_settings_header") {
        val style = LocalSanctuaryStyle.current
        CairnCard(borderColor = style.lineStrong) {
            CairnSectionTitle(
                title = "Application Settings",
                subtitle = "Themes, security, backups, reminders & extensions",
                categoryKey = "rest",
                icon = CairnIcons.Settings,
                badgeText = "Configuration"
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CairnTagBadge(text = if (cfg.pinLockEnabled) "App Lock ON" else "App Lock OFF")
                CairnTagBadge(text = "Biometric: ${if (cfg.biometricEnabled) "ON" else "OFF"}")
                CairnTagBadge(text = "Density: ${cfg.layoutDensity.replaceFirstChar { it.uppercase() }}")
                if (cfg.reducedMotion) {
                    CairnTagBadge(text = "Reduced motion")
                }
            }
            if (cfg.pinLockEnabled && cfg.isUnlocked) {
                CairnSecondaryButton(onClick = onLockNow) {
                    Text("Lock Session Now")
                }
            }
        }
    }

    item(key = "you_settings_destinations") {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            YouSectionRow(
                title = "Themes & Appearance",
                subtitle = "Preset: ${snapshot.profile.stylePresetLabel} · ${snapshot.profile.darkModeLabel} · ${cfg.layoutDensity}",
                badge = "Display",
                icon = CairnIcons.Palette,
                categoryKey = "rest",
                onClick = { onNavigate(SanctuaryRoute.SETTINGS) }
            )
            YouSectionRow(
                title = "Security & Privacy",
                subtitle = "PIN lock, biometric unlock, journal/reviews/urges protection",
                badge = if (cfg.pinLockEnabled) "Protected" else "Open",
                icon = if (cfg.pinLockEnabled) CairnIcons.ShieldCheck else CairnIcons.Shield,
                categoryKey = "rest",
                onClick = { onNavigate(SanctuaryRoute.SETTINGS) }
            )
            YouSectionRow(
                title = "Backup & Restore",
                subtitle = "Local-first encrypted export & restore flows",
                badge = "Local",
                icon = CairnIcons.Archive,
                categoryKey = "deep-work",
                onClick = { onNavigate(SanctuaryRoute.SETTINGS) }
            )
            YouSectionRow(
                title = "Reminders & Notifications",
                subtitle = "${cfg.activeRemindersCount}/${cfg.totalRemindersCount} active · Quiet hours ${cfg.quietHoursLabel} · Hard alarms ${if (cfg.allowHardAlarms) "ON" else "OFF"}",
                badge = "${cfg.activeRemindersCount} active",
                icon = CairnIcons.Clock,
                categoryKey = "joy",
                onClick = { onNavigate(SanctuaryRoute.REMINDERS) }
            )
            YouSectionRow(
                title = "Plugins & Builder",
                subtitle = "Declarative offline extensions, triggers & permissions",
                badge = "Offline",
                icon = CairnIcons.Wrench,
                categoryKey = "systems",
                onClick = { onNavigate(SanctuaryRoute.PLUGINS) }
            )
            YouSectionRow(
                title = "Visual Plugin Builder",
                subtitle = "Build custom offline routines & screens directly on device",
                badge = "Builder",
                icon = CairnIcons.Layers,
                categoryKey = "deep-work",
                onClick = { onNavigate(SanctuaryRoute.PLUGIN_EDITOR) }
            )
        }
    }
}

@Composable
private fun YouAreaHeading(
    title: String,
    subtitle: String? = null
) {
    val style = LocalSanctuaryStyle.current
    Column(
        modifier = Modifier.padding(top = 4.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = style.text,
            modifier = Modifier.semantics { heading() }
        )
        if (!subtitle.isNullOrBlank()) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = style.text2
            )
        }
    }
}

@Composable
private fun YouKeyValueRow(label: String, value: String) {
    val style = LocalSanctuaryStyle.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = style.text2,
            modifier = Modifier.padding(end = 8.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = style.text,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun YouSectionRow(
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
                modifier = Modifier.size(20.dp)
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
            Icon(
                imageVector = CairnIcons.ChevronRight,
                contentDescription = null,
                tint = style.text2,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun YouReflectJournalCard(
    journalSummary: PrivacyRedactedHomeSummary,
    isJournalLocked: Boolean,
    isReviewsLocked: Boolean,
    pinLockEnabled: Boolean,
    isUnlocked: Boolean,
    weeklyReviewsCount: Int?,
    onOpenReflect: () -> Unit,
    onLockNow: () -> Unit
) {
    val style = LocalSanctuaryStyle.current
    val restPal = style.categoryPalette("rest")
    CairnCard(borderColor = restPal.border) {
        CairnSectionTitle(
            title = "Reflect & Journal",
            subtitle = "Private daily logs, mood check-ins & weekly reviews",
            categoryKey = "rest",
            icon = if (isJournalLocked) CairnIcons.Lock else CairnIcons.FileText,
            badgeText = when {
                isJournalLocked -> "Protected"
                pinLockEnabled -> "Unlocked"
                else -> "Local"
            }
        )
        CairnSunkenBox {
            if (isJournalLocked) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = CairnIcons.Lock,
                        contentDescription = null,
                        tint = style.text2,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Protected by App Lock. Entry titles, text, tags, moods, and counts are hidden here.",
                        style = MaterialTheme.typography.labelSmall,
                        color = style.text2
                    )
                }
            } else {
                val reviewsText = if (isReviewsLocked) {
                    "Weekly reviews: Locked"
                } else {
                    "Weekly reviews: ${weeklyReviewsCount ?: 0}"
                }
                Text(
                    text = "${journalSummary.totalActiveCount} reflection record(s) stored privately on this device · ${journalSummary.todayCount} today · $reviewsText.",
                    style = MaterialTheme.typography.bodySmall,
                    color = style.text
                )
                Text(
                    text = "Private entries open inside the dedicated Reflect workspace — never previewed here.",
                    style = MaterialTheme.typography.labelSmall,
                    color = style.text2
                )
            }
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CairnPrimaryButton(onClick = onOpenReflect) {
                Text(if (isJournalLocked) "Unlock & Open Journal" else "Open Reflect & Journal")
            }
            if (pinLockEnabled && isUnlocked) {
                CairnSecondaryButton(onClick = onLockNow) {
                    Text("Lock Now")
                }
            }
        }
    }
}
