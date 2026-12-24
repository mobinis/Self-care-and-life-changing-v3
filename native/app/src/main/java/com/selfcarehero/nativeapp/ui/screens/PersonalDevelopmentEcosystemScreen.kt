package com.selfcarehero.nativeapp.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.DateTimeUtils
import com.selfcarehero.nativeapp.domain.LearningDomainProgressSnapshot
import com.selfcarehero.nativeapp.domain.LearningEcosystemState
import com.selfcarehero.nativeapp.domain.LearningEcosystemSummarySnapshot
import com.selfcarehero.nativeapp.domain.PersonalDevelopmentCurriculumCatalog
import com.selfcarehero.nativeapp.domain.PersonalDevelopmentEcosystemEngine
import com.selfcarehero.nativeapp.ui.SanctuaryViewModel
import com.selfcarehero.nativeapp.ui.closeLearningEcosystem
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
import com.selfcarehero.nativeapp.ui.dismissPersonalDevJournalSuggestion
import com.selfcarehero.nativeapp.ui.dismissPersonalDevRecommendation
import com.selfcarehero.nativeapp.ui.openEnglishStudio
import com.selfcarehero.nativeapp.ui.openLearningEcosystem
import com.selfcarehero.nativeapp.ui.openMoneyPillar
import com.selfcarehero.nativeapp.ui.openPersonalDevLesson
import com.selfcarehero.nativeapp.ui.openPersonalDevScenario
import com.selfcarehero.nativeapp.ui.restoreDismissedPersonalDevRecommendations
import com.selfcarehero.nativeapp.ui.schedulePersonalDevTimeBlock
import com.selfcarehero.nativeapp.ui.selectPersonalDevDomain
import com.selfcarehero.nativeapp.ui.selectPersonalDevMode
import com.selfcarehero.nativeapp.ui.theme.LocalSanctuaryStyle
import com.selfcarehero.nativeapp.ui.togglePersonalDevPreferredDomain

/**
 * Cairn Phase 5 — Shared Personal Development Ecosystem Workspace.
 * Covers Domains A–F using a single reusable progression, competency, scenario,
 * spaced-review, and Journal->Practice infrastructure alongside a read-only bridge
 * to the Phase 4 Everyday English Speaking Studio.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PersonalDevelopmentEcosystemWorkspaceOverlay(
    viewModel: SanctuaryViewModel,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val style = LocalSanctuaryStyle.current
    val appState by viewModel.appState.collectAsState()
    var today by remember { mutableStateOf(DateTimeUtils.todayStr()) }
    val lowEnergy = appState.lowEnergyMode || appState.mvdModeEnabled == true

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        val fresh = DateTimeUtils.todayStr()
        if (fresh != today) today = fresh
    }

    val eco = remember(appState.learningEcosystem) {
        PersonalDevelopmentEcosystemEngine.sanitizeState(appState.learningEcosystem)
    }
    val summary = remember(
        appState.learningEcosystem,
        appState.englishPracticeStudio,
        appState.jr,
        appState.lowEnergyMode,
        appState.mvdModeEnabled,
        today
    ) {
        PersonalDevelopmentEcosystemEngine.computeEcosystemSummary(appState, today)
    }
    val activeDomain = remember(eco.activeDomainId) {
        PersonalDevelopmentCurriculumCatalog.domainById(eco.activeDomainId)
            ?: PersonalDevelopmentCurriculumCatalog.DOMAINS.firstOrNull()
    }
    val activeLesson = remember(eco.activeLessonId, activeDomain?.id) {
        eco.activeLessonId?.let { PersonalDevelopmentCurriculumCatalog.lessonById(it) }
            ?: activeDomain?.let { PersonalDevelopmentCurriculumCatalog.lessonsForDomain(it.id).firstOrNull() }
    }

    val tabs = remember {
        listOf(
            "domains" to "Domains",
            "path" to "Path",
            "lesson" to "Lesson",
            "scenarios" to "Scenarios",
            "review" to "Review"
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(style.bg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        // Editorial top bar matching EnglishPracticeStudioScreen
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
                        .semantics { contentDescription = "Back from Personal Development Ecosystem" }
                ) {
                    Icon(
                        imageVector = CairnIcons.ChevronLeft,
                        contentDescription = null,
                        tint = style.text
                    )
                }
                CategoryIconTile(category = activeDomain?.categoryKey ?: "learning", size = CategoryTileSize.SM)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Personal Development Ecosystem",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = style.displayFontFamily
                        ),
                        fontWeight = FontWeight.SemiBold,
                        color = style.text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        text = "6 connected domains · Honest evidence progress",
                        style = MaterialTheme.typography.labelSmall,
                        color = style.text2,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Studio mode tabs
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(tabs, key = { it.first }) { (modeId, label) ->
                val badge = if (modeId == "review" && summary.cappedDueReviewCount > 0) {
                    " (${summary.cappedDueReviewCount})"
                } else ""
                CairnSelectChip(
                    label = "$label$badge",
                    selected = eco.activeStudioMode == modeId,
                    onClick = { viewModel.selectPersonalDevMode(modeId) }
                )
            }
            item(key = "bridge-money-pillar") {
                CairnSelectChip(
                    label = "Money Pillar ↗",
                    selected = false,
                    onClick = {
                        viewModel.closeLearningEcosystem()
                        viewModel.openMoneyPillar("overview")
                    }
                )
            }
            item(key = "bridge-whole-life") {
                CairnSelectChip(
                    label = "All 16 Domains ↗",
                    selected = false,
                    onClick = {
                        viewModel.closeLearningEcosystem()
                        viewModel.selectGrowthHub(com.selfcarehero.nativeapp.ui.GrowthHub.DOMAINS)
                    }
                )
            }
        }

        CairnEditorialDivider(modifier = Modifier.padding(top = 4.dp))

        when (eco.activeStudioMode) {
            "domains" -> EcosystemDomainsTab(
                eco = eco,
                summary = summary,
                lowEnergy = lowEnergy,
                viewModel = viewModel
            )
            "path" -> EcosystemPathTab(
                eco = eco,
                summary = summary,
                viewModel = viewModel
            )
            "lesson" -> if (activeLesson != null) {
                EcosystemLessonTab(
                    eco = eco,
                    lesson = activeLesson,
                    lowEnergy = lowEnergy,
                    viewModel = viewModel,
                    onOpenEnglishScenario = { scenarioId ->
                        viewModel.closeLearningEcosystem()
                        viewModel.openEnglishStudio(mode = "scenarios", scenarioId = scenarioId)
                    }
                )
            } else {
                EcosystemDomainsTab(
                    eco = eco,
                    summary = summary,
                    lowEnergy = lowEnergy,
                    viewModel = viewModel
                )
            }
            "scenarios" -> EcosystemScenariosTab(
                eco = eco,
                viewModel = viewModel
            )
            "review" -> EcosystemReviewAndEvidenceTab(
                eco = eco,
                summary = summary,
                todayStr = today,
                lowEnergy = lowEnergy,
                viewModel = viewModel
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EcosystemDomainsTab(
    eco: LearningEcosystemState,
    summary: LearningEcosystemSummarySnapshot,
    lowEnergy: Boolean,
    viewModel: SanctuaryViewModel
) {
    val style = LocalSanctuaryStyle.current
    val learnPalette = style.categoryPalette("learning")
    val rec = summary.primaryRecommendation

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item(key = "eco-overview") {
            CairnCard(borderColor = learnPalette.border) {
                CairnSectionTitle(
                    title = "Connected Transformation Studio",
                    subtitle = "Progress requires real exercises, scenarios, or logged real-world attempts",
                    categoryKey = "learning",
                    icon = CairnIcons.Sparkles
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CairnStatPill(label = "Lessons", value = "${summary.completedLessonsCount}/${summary.totalLessonsCount}", categoryKey = "learning")
                    CairnStatPill(label = "Scenarios", value = "${summary.completedScenariosCount}/${summary.totalScenariosCount}", categoryKey = "relationships")
                    CairnStatPill(label = "Applied", value = "${summary.totalAppliedChallenges}", categoryKey = "body")
                    CairnStatPill(
                        label = "Recall today",
                        value = if (lowEnergy) "0 (calm)" else "${summary.cappedDueReviewCount}/${summary.dailyReviewCap}",
                        categoryKey = "mind"
                    )
                }
                CairnProgressTrack(
                    progress = summary.overallProgressPercent / 100f,
                    categoryKey = "learning",
                    indicatorColor = learnPalette.ink
                )
                if (summary.englishStudioTotalLessons > 0) {
                    Text(
                        text = "Phase 4 English Speaking Studio (tracked separately as language fluency): ${summary.englishStudioCompletedLessons}/${summary.englishStudioTotalLessons} lessons completed.",
                        style = MaterialTheme.typography.labelSmall,
                        color = style.text2
                    )
                }
            }
        }

        item(key = "eco-primary-rec") {
            CairnCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CairnTagBadge(
                        text = if (rec.isLowEnergyAdapted) "Low-Energy 2-Min" else "Recommended Next Step",
                        isEmber = rec.isLowEnergyAdapted
                    )
                    Text(
                        text = "${rec.estimatedMinutes} min",
                        style = MaterialTheme.typography.labelSmall,
                        color = style.text2
                    )
                }
                Text(
                    text = rec.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text,
                    modifier = Modifier.semantics { heading() }
                )
                Text(
                    text = rec.reason,
                    style = MaterialTheme.typography.bodySmall,
                    color = style.text2
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CairnPrimaryButton(
                        onClick = {
                            when {
                                rec.targetMode == "review" -> viewModel.selectPersonalDevMode("review")
                                rec.targetLessonId != null -> viewModel.openPersonalDevLesson(rec.targetLessonId)
                                rec.targetScenarioId != null -> viewModel.openPersonalDevScenario(rec.targetScenarioId)
                                else -> viewModel.selectPersonalDevDomain(rec.targetDomainId, openPath = true)
                            }
                        }
                    ) {
                        Text(text = rec.actionLabel)
                    }
                    if (rec.targetLessonId != null) {
                        CairnSecondaryButton(
                            onClick = {
                                viewModel.schedulePersonalDevTimeBlock(rec.targetLessonId, rec.estimatedMinutes)
                            }
                        ) {
                            Text(text = "Schedule Block")
                        }
                    }
                    CairnSecondaryButton(
                        onClick = { viewModel.dismissPersonalDevRecommendation(rec.id) },
                        modifier = Modifier.semantics { contentDescription = "Dismiss recommendation" }
                    ) {
                        Text(text = "Dismiss", maxLines = 1)
                    }
                    if (summary.dismissedRecommendationsCount > 0) {
                        CairnSecondaryButton(
                            onClick = { viewModel.restoreDismissedPersonalDevRecommendations() },
                            modifier = Modifier.semantics { contentDescription = "Restore dismissed recommendations" }
                        ) {
                            Text(text = "Show dismissed (${summary.dismissedRecommendationsCount})", maxLines = 1)
                        }
                    }
                }
            }
        }

        if (summary.journalSuggestions.isNotEmpty()) {
            item(key = "eco-journal-bridge") {
                val jb = summary.journalSuggestions.first()
                CairnCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CairnTagBadge(text = "Journal -> Practice")
                        CairnSecondaryButton(
                            onClick = { viewModel.dismissPersonalDevJournalSuggestion(jb.id) },
                            modifier = Modifier.semantics { contentDescription = "Dismiss suggestion" }
                        ) {
                            Text(text = "Dismiss")
                        }
                    }
                    Text(
                        text = jb.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text
                    )
                    Text(
                        text = jb.reason,
                        style = MaterialTheme.typography.bodySmall,
                        color = style.text2
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CairnSecondaryButton(
                            onClick = {
                                if (jb.lessonId != null) viewModel.openPersonalDevLesson(jb.lessonId)
                                else if (jb.scenarioId != null) viewModel.openPersonalDevScenario(jb.scenarioId)
                            }
                        ) {
                            Text(text = "Open (${jb.estimatedMinutes} min)")
                        }
                        if (jb.englishStudioScenarioId != null) {
                            CairnSecondaryButton(
                                onClick = {
                                    viewModel.closeLearningEcosystem()
                                    viewModel.openEnglishStudio(mode = "scenarios", scenarioId = jb.englishStudioScenarioId)
                                }
                            ) {
                                Text(text = "English Studio")
                            }
                        }
                    }
                }
            }
        }

        items(summary.domainSnapshots, key = { it.domain.id }) { snap ->
            DomainDirectoryCard(
                snapshot = snap,
                isActive = snap.domain.id == eco.activeDomainId,
                onOpenPath = { viewModel.selectPersonalDevDomain(snap.domain.id, openPath = true) },
                onTogglePreferred = { viewModel.togglePersonalDevPreferredDomain(snap.domain.id) },
                onOpenEnglishStudio = {
                    viewModel.closeLearningEcosystem()
                    viewModel.openEnglishStudio(mode = "path")
                }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DomainDirectoryCard(
    snapshot: LearningDomainProgressSnapshot,
    isActive: Boolean,
    onOpenPath: () -> Unit,
    onTogglePreferred: () -> Unit,
    onOpenEnglishStudio: () -> Unit
) {
    val style = LocalSanctuaryStyle.current
    val d = snapshot.domain
    val palette = style.categoryPalette(d.categoryKey)

    CairnCard(borderColor = if (isActive) palette.ink else palette.border) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CategoryIconTile(category = d.categoryKey, size = CategoryTileSize.SM)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${d.code}. ${d.title}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text
                    )
                    Text(
                        text = "${snapshot.mandatoryCompleted}/${snapshot.mandatoryTotal} core" +
                            (if (snapshot.optionalTotal > 0) " · ${snapshot.optionalCompleted}/${snapshot.optionalTotal} optional" else "") +
                            " · ${snapshot.appliedCount} applied · ${snapshot.completedScenarios}/${snapshot.totalScenarios} scenarios",
                        style = MaterialTheme.typography.labelSmall,
                        color = style.text2,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            CairnSelectChip(
                label = if (snapshot.isPreferred) "Focus" else "+ Focus",
                selected = snapshot.isPreferred,
                onClick = onTogglePreferred
            )
        }

        Text(
            text = d.subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = style.text2
        )
        Text(
            text = "Why it matters: ${d.whyItMatters}",
            style = MaterialTheme.typography.labelSmall,
            color = style.text
        )
        CairnProgressTrack(
            progress = snapshot.progressPercent / 100f,
            categoryKey = d.categoryKey,
            indicatorColor = palette.ink
        )
        if (!d.nonClinicalDisclaimer.isNullOrBlank()) {
            CairnSunkenBox {
                Text(
                    text = d.nonClinicalDisclaimer,
                    style = MaterialTheme.typography.labelSmall,
                    color = style.text2
                )
            }
        }
        if (!d.ethicalNote.isNullOrBlank()) {
            Text(
                text = d.ethicalNote,
                style = MaterialTheme.typography.labelSmall,
                color = palette.ink
            )
        }
        if (!snapshot.englishStudioBridgeNote.isNullOrBlank()) {
            Text(
                text = snapshot.englishStudioBridgeNote,
                style = MaterialTheme.typography.labelSmall,
                color = style.text2
            )
        }
        if (snapshot.crossDomainLinks.isNotEmpty()) {
            CairnSunkenBox {
                Text(
                    text = "Related domains (optional bridges)",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text
                )
                snapshot.crossDomainLinks.forEach { link ->
                    val target = PersonalDevelopmentCurriculumCatalog.domainById(link.targetDomainId)
                    Text(
                        text = "${target?.code ?: "?"}. ${link.conceptBridge}: ${link.educationalReason}",
                        style = MaterialTheme.typography.labelSmall,
                        color = style.text2
                    )
                }
            }
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CairnPrimaryButton(onClick = onOpenPath) {
                Text(text = if (snapshot.completedLessons == 0) "Start Domain ${d.code}" else "Continue Path")
            }
            if (d.linksToEnglishStudio) {
                CairnSecondaryButton(onClick = onOpenEnglishStudio) {
                    Text(text = "Open English Studio")
                }
            }
        }
    }
}

/**
 * Reusable entry card surfaced inside GrowthHub.LIBRARY and compactly on TodayScreen.
 * Does not alter GrowthHub (14) or SanctuaryRoute (12).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PersonalDevelopmentEcosystemEntryCard(
    appState: AppState,
    todayStr: String,
    viewModel: SanctuaryViewModel,
    compactMode: Boolean = false
) {
    val style = LocalSanctuaryStyle.current
    val mindPalette = style.categoryPalette("mind")
    val summary = remember(
        appState.learningEcosystem,
        appState.englishPracticeStudio,
        appState.jr,
        appState.lowEnergyMode,
        appState.mvdModeEnabled,
        todayStr
    ) {
        PersonalDevelopmentEcosystemEngine.computeEcosystemSummary(appState, todayStr)
    }
    val rec = summary.primaryRecommendation

    Surface(
        shape = RoundedCornerShape(style.controlCorner),
        color = mindPalette.soft,
        border = BorderStroke(1.dp, mindPalette.border),
        tonalElevation = 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(role = Role.Button) {
                viewModel.openLearningEcosystem(mode = "domains")
            }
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
                    CategoryIconTile(category = "mind", size = CategoryTileSize.SM)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Personal Development Ecosystem",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = mindPalette.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${summary.completedLessonsCount}/${summary.totalLessonsCount} lessons · 6 domains · ${summary.totalAppliedChallenges} applied",
                            style = MaterialTheme.typography.labelSmall,
                            color = style.text2,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                CairnTagBadge(
                    text = if (summary.cappedDueReviewCount > 0) "${summary.cappedDueReviewCount} due" else "Open",
                    tint = mindPalette.ink,
                    background = style.surface,
                    border = mindPalette.border
                )
            }
            if (!compactMode) {
                Text(
                    text = "Psychology, Social Dynamics, Communication, Habits, Critical Thinking & Emotional Skills (non-clinical).",
                    style = MaterialTheme.typography.bodySmall,
                    color = style.text2
                )
                CairnProgressTrack(
                    progress = summary.overallProgressPercent / 100f,
                    categoryKey = "mind",
                    indicatorColor = mindPalette.ink
                )
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Next: ${rec.title}",
                    style = MaterialTheme.typography.labelSmall,
                    color = style.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
