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
import androidx.compose.foundation.lazy.items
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
import com.selfcarehero.nativeapp.domain.EnglishFlagshipCurriculumCatalog
import com.selfcarehero.nativeapp.domain.EnglishPracticeStudioEngine
import com.selfcarehero.nativeapp.domain.MoneyPillarCurriculumCatalog
import com.selfcarehero.nativeapp.domain.MoneyPillarEngine
import com.selfcarehero.nativeapp.domain.PersonalDevelopmentCurriculumCatalog
import com.selfcarehero.nativeapp.domain.PersonalDevelopmentEcosystemEngine
import com.selfcarehero.nativeapp.domain.SpacedRepetitionEngine
import com.selfcarehero.nativeapp.ui.GrowthHub
import com.selfcarehero.nativeapp.ui.SanctuaryRoute
import com.selfcarehero.nativeapp.ui.SanctuaryViewModel
import com.selfcarehero.nativeapp.ui.components.CairnCard
import com.selfcarehero.nativeapp.ui.components.CairnIcons
import com.selfcarehero.nativeapp.ui.components.CairnPrimaryButton
import com.selfcarehero.nativeapp.ui.components.CairnProgressTrack
import com.selfcarehero.nativeapp.ui.components.CairnSecondaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSectionTitle
import com.selfcarehero.nativeapp.ui.components.CairnStatPill
import com.selfcarehero.nativeapp.ui.components.CairnSunkenBox
import com.selfcarehero.nativeapp.ui.components.CairnTagBadge
import com.selfcarehero.nativeapp.ui.openEnglishStudio
import com.selfcarehero.nativeapp.ui.openLearningEcosystem
import com.selfcarehero.nativeapp.ui.openMoneyPillar
import com.selfcarehero.nativeapp.ui.theme.LocalSanctuaryStyle

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LearnHubScreen(
    viewModel: SanctuaryViewModel,
    onNavigate: (SanctuaryRoute) -> Unit,
    onNavigateGrowth: (GrowthHub) -> Unit
) {
    val style = LocalSanctuaryStyle.current
    val appState by viewModel.appState.collectAsState()
    val today = remember(appState.lastVisitDate) { DateTimeUtils.todayStr() }

    val ecoSummary = remember(appState, today) {
        PersonalDevelopmentEcosystemEngine.computeEcosystemSummary(appState, today)
    }
    val ecoState = remember(appState.learningEcosystem) {
        PersonalDevelopmentEcosystemEngine.sanitizeState(appState.learningEcosystem)
    }
    val englishState = remember(appState.englishPracticeStudio) {
        EnglishPracticeStudioEngine.sanitizeState(appState.englishPracticeStudio)
    }
    val englishLesson = remember(englishState.activeLessonId) {
        EnglishFlagshipCurriculumCatalog.lessonById(englishState.activeLessonId)
    }
    val moneyState = remember(appState.moneyPillar) {
        MoneyPillarEngine.sanitizeState(appState.moneyPillar)
    }
    val moneyLessonsDone = remember(moneyState.lessonProgress) {
        moneyState.lessonProgress.values.count { it.exercisePassed }
    }
    val dueRecallCount = remember(appState.learnedItems, today) {
        SpacedRepetitionEngine.getDueLearnedItems(appState.learnedItems.orEmpty(), today).size
    }
    val activeLesson = remember(ecoState.activeLessonId) {
        ecoState.activeLessonId?.let { PersonalDevelopmentCurriculumCatalog.lessonById(it) }
    }

    val learnPal = style.categoryPalette("learning")
    val systemsPal = style.categoryPalette("systems")

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        // Overview stats
        item(key = "learn-overview-stats") {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CairnStatPill(
                    label = "Dev Lessons",
                    value = "${ecoSummary.completedLessonsCount}/${ecoSummary.totalLessonsCount}",
                    categoryKey = "learning",
                    icon = CairnIcons.Brain,
                    modifier = Modifier.weight(1f)
                )
                CairnStatPill(
                    label = "Due Recall",
                    value = "$dueRecallCount",
                    categoryKey = if (dueRecallCount > 0) "health" else "rest",
                    icon = CairnIcons.Sparkles,
                    modifier = Modifier.weight(1f)
                )
                CairnStatPill(
                    label = "Money",
                    value = "$moneyLessonsDone/${MoneyPillarCurriculumCatalog.lessons.size}",
                    categoryKey = "systems",
                    icon = CairnIcons.Coins,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // First-class Personal Development & Psychology Hub Card
        item(key = "learn-personal-dev-hero") {
            CairnCard(borderColor = learnPal.border) {
                CairnSectionTitle(
                    title = "Personal Development & Psychology",
                    subtitle = "Structured lessons, scenarios, reflections & spaced review",
                    categoryKey = "learning",
                    icon = CairnIcons.Brain
                )
                val resumeTitle = activeLesson?.title ?: "Start from Foundations"
                Text(
                    text = if (ecoSummary.completedLessonsCount > 0) {
                        "Resume: $resumeTitle"
                    } else {
                        "First-class 6-domain curriculum covering psychology, social dynamics, communication, habits, critical thinking, and emotional regulation."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = style.text
                )
                CairnSunkenBox {
                    Text(
                        text = "Evidence honesty: Keyword checks, quizzes, self-reports, and private reflections are tracked separately from real-world applied evidence.",
                        style = MaterialTheme.typography.labelSmall,
                        color = style.text2
                    )
                }
                val ratio = if (ecoSummary.totalLessonsCount > 0) {
                    ecoSummary.completedLessonsCount.toFloat() / ecoSummary.totalLessonsCount.toFloat()
                } else 0f
                CairnProgressTrack(progress = ratio, categoryKey = "learning", indicatorColor = learnPal.ink)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CairnPrimaryButton(
                        onClick = {
                            viewModel.openLearningEcosystem(
                                mode = if (activeLesson != null && ecoSummary.completedLessonsCount > 0) "lesson" else "domains",
                                lessonId = if (ecoSummary.completedLessonsCount > 0) activeLesson?.id else null
                            )
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (ecoSummary.completedLessonsCount > 0) "Resume Path" else "Explore 6 Domains")
                    }
                    CairnSecondaryButton(
                        onClick = { viewModel.openLearningEcosystem(mode = "review") },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Review (${ecoSummary.dueReviewCountTotal})")
                    }
                }
            }
        }

        // All 6 Personal Dev Domains directly discoverable
        item(key = "learn-domains-heading") {
            Text(
                text = "Personal Development Domains",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = style.text,
                modifier = Modifier
                    .padding(top = 4.dp)
                    .semantics { heading() }
            )
        }

        items(ecoSummary.domainSnapshots, key = { it.domain.id }) { snap ->
            val domPal = style.categoryPalette(snap.domain.categoryKey)
            Surface(
                shape = RoundedCornerShape(style.controlCorner),
                color = style.surface,
                border = BorderStroke(1.dp, domPal.border),
                tonalElevation = 0.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .clickable(role = Role.Button) {
                        viewModel.openLearningEcosystem(mode = "path", domainId = snap.domain.id)
                    }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "${snap.domain.code}. ${snap.domain.title}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = style.text,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${snap.completedLessons}/${snap.totalLessons} lessons · ${snap.domain.shortTitle}",
                            style = MaterialTheme.typography.labelSmall,
                            color = style.text2,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        CairnTagBadge(
                            text = "${snap.progressPercent}%",
                            tint = domPal.ink,
                            background = domPal.soft,
                            border = domPal.border
                        )
                        Icon(
                            imageVector = CairnIcons.ChevronRight,
                            contentDescription = null,
                            tint = style.text2,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        // Core Study & Skill Studios
        item(key = "learn-studios-heading") {
            Text(
                text = "Studios, Languages & Study Tools",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = style.text,
                modifier = Modifier
                    .padding(top = 6.dp)
                    .semantics { heading() }
            )
        }

        item(key = "learn-studios-grid") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                LearnDestinationRow(
                    title = "English Practice Studio",
                    subtitle = englishLesson?.title?.let { "Resume: $it" } ?: "Speaking drills, scenarios & everyday fluency",
                    badge = "Studio",
                    icon = CairnIcons.BookOpen,
                    categoryKey = "relationships",
                    onClick = { viewModel.openEnglishStudio() }
                )
                LearnDestinationRow(
                    title = "Financial Literacy & Money",
                    subtitle = "7 practical tracks, ${MoneyPillarCurriculumCatalog.lessons.size} lessons & budgeting literacy",
                    badge = "$moneyLessonsDone done",
                    icon = CairnIcons.Coins,
                    categoryKey = "systems",
                    onClick = { viewModel.openMoneyPillar(tab = "learn") }
                )
                LearnDestinationRow(
                    title = "Feynman Recall & Spaced Review",
                    subtitle = if (dueRecallCount > 0) "$dueRecallCount item(s) due today for active recall" else "All caught up — teach concepts back to retain",
                    badge = if (dueRecallCount > 0) "$dueRecallCount due" else "Caught up",
                    icon = CairnIcons.Sparkles,
                    categoryKey = "learning",
                    onClick = { onNavigateGrowth(GrowthHub.RECALL) }
                )
                LearnDestinationRow(
                    title = "Library, Books & .clx Packs",
                    subtitle = "Reading tracker, courses, universal .clx packs & custom links",
                    badge = "${appState.bookResources.size} books",
                    icon = CairnIcons.Layers,
                    categoryKey = "deep-work",
                    onClick = { onNavigateGrowth(GrowthHub.LIBRARY) }
                )
                LearnDestinationRow(
                    title = "Explorations & Open Questions",
                    subtitle = "Curiosity sandbox, research prompts & saved discoveries",
                    badge = "${appState.explorationItems.orEmpty().size} items",
                    icon = CairnIcons.Lightbulb,
                    categoryKey = "joy",
                    onClick = { onNavigateGrowth(GrowthHub.EXPLORATION) }
                )
            }
        }

        // Cross-links
        item(key = "learn-cross-links") {
            CairnCard(borderColor = systemsPal.border) {
                Text(
                    text = "Connect Learning to Action",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CairnSecondaryButton(onClick = { onNavigate(SanctuaryRoute.TIME_BLOCK) }) {
                        Text("Schedule Study Block")
                    }
                    CairnSecondaryButton(onClick = { onNavigate(SanctuaryRoute.VAULT) }) {
                        Text("Open Knowledge Vault")
                    }
                }
            }
        }
    }
}

@Composable
private fun LearnDestinationRow(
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
