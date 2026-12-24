package com.selfcarehero.nativeapp.ui.screens

import android.widget.Toast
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.selfcarehero.nativeapp.domain.CuratedLibraryState
import com.selfcarehero.nativeapp.domain.LearnCategoryEntry
import com.selfcarehero.nativeapp.domain.LearnCompletionFilter
import com.selfcarehero.nativeapp.domain.LearnContinueItem
import com.selfcarehero.nativeapp.domain.LearnContinueKind
import com.selfcarehero.nativeapp.domain.LearnDomainDetail
import com.selfcarehero.nativeapp.domain.LearnLibraryResourceEntry
import com.selfcarehero.nativeapp.domain.LearnLibraryTypeFilter
import com.selfcarehero.nativeapp.domain.LearnSection
import com.selfcarehero.nativeapp.domain.LearnWorkspaceEngine
import com.selfcarehero.nativeapp.domain.LearnWorkspaceSnapshot
import com.selfcarehero.nativeapp.domain.ResearchDiscoveryEngine
import com.selfcarehero.nativeapp.domain.ResearchDiscoveryFilters
import com.selfcarehero.nativeapp.domain.ResearchDiscoveryTab
import com.selfcarehero.nativeapp.domain.SafeExternalLinkPolicy
import com.selfcarehero.nativeapp.ui.GrowthHub
import com.selfcarehero.nativeapp.ui.SanctuaryRoute
import com.selfcarehero.nativeapp.ui.SanctuaryViewModel
import com.selfcarehero.nativeapp.ui.openCuratedResourceDetail
import com.selfcarehero.nativeapp.ui.openResearchPackDetail
import com.selfcarehero.nativeapp.ui.components.CairnCard
import com.selfcarehero.nativeapp.ui.components.CairnEmptyState
import com.selfcarehero.nativeapp.ui.components.CairnIcons
import com.selfcarehero.nativeapp.ui.components.CairnPrimaryButton
import com.selfcarehero.nativeapp.ui.components.CairnProgressTrack
import com.selfcarehero.nativeapp.ui.components.CairnSearchField
import com.selfcarehero.nativeapp.ui.components.CairnSecondaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSectionTitle
import com.selfcarehero.nativeapp.ui.components.CairnSelectChip
import com.selfcarehero.nativeapp.ui.components.CairnStatPill
import com.selfcarehero.nativeapp.ui.components.CairnSunkenBox
import com.selfcarehero.nativeapp.ui.components.CairnTagBadge
import com.selfcarehero.nativeapp.ui.theme.LocalSanctuaryStyle

@OptIn(ExperimentalLayoutApi::class)
fun LazyListScope.learnOverviewSection(
    snapshot: LearnWorkspaceSnapshot,
    onSelectSection: (LearnSection) -> Unit,
    onOpenPersonalDev: (mode: String?, domainId: String?, lessonId: String?, scenarioId: String?) -> Unit,
    onOpenEnglish: (mode: String?, lessonId: String?, scenarioId: String?) -> Unit,
    onOpenMoneyLearn: () -> Unit,
    onNavigate: (SanctuaryRoute) -> Unit,
    onNavigateGrowth: (GrowthHub) -> Unit,
    onSelectLibraryType: (LearnLibraryTypeFilter) -> Unit,
    onOpenResourceCapture: () -> Unit = {},
    onOpenFieldbook: () -> Unit = {}
) {
    // Summary stat row (strictly derived from real canonical counts)
    item(key = "learn_overview_stats") {
        val eco = snapshot.ecoSummary
        val practice = snapshot.practiceSummary
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CairnStatPill(
                label = "Dev Lessons",
                value = "${eco.completedLessonsCount}/${eco.totalLessonsCount}",
                categoryKey = "learning",
                icon = CairnIcons.Brain,
                modifier = Modifier.weight(1f)
            )
            CairnStatPill(
                label = "Due Recall",
                value = "${practice.totalDueNow}",
                categoryKey = if (practice.totalDueNow > 0) "health" else "rest",
                icon = CairnIcons.RefreshCw,
                modifier = Modifier.weight(1f)
            )
            CairnStatPill(
                label = "Money",
                value = "${snapshot.moneyLessonsDone}/${snapshot.moneyLessonsTotal}",
                categoryKey = "systems",
                icon = CairnIcons.Coins,
                modifier = Modifier.weight(1f)
            )
        }
    }

    // Direct 1-tap destinations for studio/capture areas not directly represented by the section tabs above
    item(key = "learn_direct_destinations") {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            CairnSelectChip(
                label = "Psychology & Dev",
                selected = false,
                onClick = { onOpenPersonalDev("domains", null, null, null) },
                categoryKey = "learning"
            )
            CairnSelectChip(
                label = "English Studio",
                selected = false,
                onClick = { onOpenEnglish(null, null, null) },
                categoryKey = "learning"
            )
            CairnSelectChip(
                label = "Financial Literacy",
                selected = false,
                onClick = onOpenMoneyLearn,
                categoryKey = "systems"
            )
            CairnSelectChip(
                label = "Add / Import Resource",
                selected = false,
                onClick = onOpenResourceCapture,
                categoryKey = "learning",
                isEmberHighlight = true
            )
        }
    }

    // 1. Continue Learning
    item(key = "learn_continue_heading") {
        LearnAreaHeading(
            title = "Continue Learning",
            subtitle = if (snapshot.continueItems.isNotEmpty()) {
                "Resume real saved work across lessons, reviews & reading"
            } else {
                "Only unfinished saved items appear here"
            }
        )
    }

    if (snapshot.continueItems.isEmpty()) {
        item(key = "learn_continue_empty") {
            CairnEmptyState(
                title = "No unfinished lessons yet",
                message = "Nothing is marked active until you start a lesson, scenario, reading item, or recall card. Pick a domain or category below to begin.",
                icon = CairnIcons.Compass,
                categoryKey = "learning",
                action = {
                    CairnPrimaryButton(
                        onClick = { onOpenPersonalDev("domains", null, null, null) }
                    ) {
                        Text("Explore 6 Domains")
                    }
                }
            )
        }
    } else {
        items(snapshot.continueItems, key = { it.id }) { item ->
            LearnContinueCard(
                item = item,
                onClick = {
                    when (item.kind) {
                        LearnContinueKind.PERSONAL_DEV_LESSON,
                        LearnContinueKind.PERSONAL_DEV_ASSESSMENT ->
                            onOpenPersonalDev("lesson", item.targetDomainId, item.targetLessonId, null)
                        LearnContinueKind.PERSONAL_DEV_SCENARIO ->
                            onOpenPersonalDev("scenarios", item.targetDomainId, null, item.targetScenarioId)
                        LearnContinueKind.ENGLISH_LESSON ->
                            onOpenEnglish("lesson", item.targetLessonId, null)
                        LearnContinueKind.MONEY_LESSON ->
                            onOpenMoneyLearn()
                        LearnContinueKind.COURSE_LESSON -> {
                            onSelectLibraryType(LearnLibraryTypeFilter.COURSE)
                            onSelectSection(LearnSection.LIBRARY)
                        }
                        LearnContinueKind.BOOK -> {
                            onSelectLibraryType(LearnLibraryTypeFilter.BOOK)
                            onSelectSection(LearnSection.LIBRARY)
                        }
                        LearnContinueKind.CLX_UNIT -> {
                            onSelectLibraryType(LearnLibraryTypeFilter.CLX)
                            onSelectSection(LearnSection.LIBRARY)
                        }
                        LearnContinueKind.DUE_RECALL ->
                            onSelectSection(LearnSection.PRACTICE)
                    }
                }
            )
        }
    }

    // 2. Personal Development & Psychology (preserves exact test-contract title)
    item(key = "learn_personal_dev_hero") {
        val style = LocalSanctuaryStyle.current
        val learnPal = style.categoryPalette("learning")
        val eco = snapshot.ecoSummary
        val report = snapshot.curriculumReport
        val resumeItem = snapshot.continueItems.firstOrNull {
            it.kind == LearnContinueKind.PERSONAL_DEV_LESSON ||
                it.kind == LearnContinueKind.PERSONAL_DEV_ASSESSMENT
        }
        val ratio = if (eco.totalLessonsCount > 0) {
            eco.completedLessonsCount.toFloat() / eco.totalLessonsCount.toFloat()
        } else 0f

        CairnCard(borderColor = learnPal.border) {
            CairnSectionTitle(
                title = "Personal Development & Psychology",
                subtitle = "Six structured domains · lessons, scenarios, reflections & spaced review",
                categoryKey = "learning",
                icon = CairnIcons.Brain,
                badgeText = if (report.hasAdvancedContent) "All levels" else "Foundations → Applied"
            )
            Text(
                text = if (resumeItem != null) {
                    "In progress: ${resumeItem.title}"
                } else {
                    "Structured curriculum covering psychology, human behaviour, communication, habits, critical thinking, and emotional regulation."
                },
                style = MaterialTheme.typography.bodySmall,
                color = style.text
            )
            CairnSunkenBox {
                Text(
                    text = "Curriculum depth: ${report.coreLessons} core + ${report.optionalLessons} optional lessons, ${report.totalScenarios} scenarios (${report.validatedConceptLessons} validated concepts, ${report.frameworkLessons} structured frameworks). ${if (!report.hasAdvancedContent) "Advanced/clinical modules are not yet available." else ""}".trim(),
                    style = MaterialTheme.typography.labelSmall,
                    color = style.text2
                )
                Text(
                    text = "Evidence honesty: Keyword checks, quizzes, self-reports, and private reflections are tracked separately from real-world applied evidence.",
                    style = MaterialTheme.typography.labelSmall,
                    color = style.text2
                )
            }
            CairnProgressTrack(
                progress = ratio,
                categoryKey = "learning",
                indicatorColor = learnPal.ink,
                contentDescriptionText = "${eco.completedLessonsCount} of ${eco.totalLessonsCount} Personal Development lessons completed"
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CairnPrimaryButton(
                    onClick = {
                        if (resumeItem != null && resumeItem.targetLessonId != null) {
                            onOpenPersonalDev("lesson", resumeItem.targetDomainId, resumeItem.targetLessonId, null)
                        } else {
                            onOpenPersonalDev("domains", null, null, null)
                        }
                    }
                ) {
                    Text(if (resumeItem != null) "Resume Lesson" else "Explore 6 Domains")
                }
                CairnSecondaryButton(
                    onClick = { onSelectSection(LearnSection.DOMAINS) }
                ) {
                    Text("Domain Details")
                }
                CairnSecondaryButton(
                    onClick = { onOpenPersonalDev("review", null, null, null) }
                ) {
                    Text("Review (${eco.dueReviewCountTotal})")
                }
            }
        }
    }

    items(snapshot.domainDetails, key = { "overview_${it.snapshot.domain.id}" }) { detail ->
        val snap = detail.snapshot
        val style = LocalSanctuaryStyle.current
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
                    onOpenPersonalDev("path", snap.domain.id, null, null)
                }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "${snap.domain.code}. ${snap.domain.title}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${snap.completedLessons}/${snap.totalLessons} lessons · ${snap.completedScenarios}/${snap.totalScenarios} scenarios · ${detail.validatedCount} validated / ${detail.frameworkCount} frameworks",
                        style = MaterialTheme.typography.labelSmall,
                        color = style.text2,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CairnTagBadge(
                        text = "${snap.completedLessons}/${snap.totalLessons}",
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

    // 3. Learning Categories
    item(key = "learn_categories_heading") {
        LearnAreaHeading(
            title = "Learning Categories",
            subtitle = "Psychology, behaviour, communication, critical thinking, money literacy, language & more"
        )
    }

    items(snapshot.categories, key = { it.id }) { cat ->
        LearnCategoryRow(
            entry = cat,
            onClick = {
                when (cat.targetKind) {
                    "pd_domain" -> onOpenPersonalDev("path", cat.targetId, null, null)
                    "money_learn" -> onOpenMoneyLearn()
                    "english" -> onOpenEnglish(null, null, null)
                    "exploration" -> onNavigateGrowth(GrowthHub.EXPLORATION)
                    "library" -> onSelectSection(LearnSection.LIBRARY)
                    "recall" -> onNavigateGrowth(GrowthHub.RECALL)
                }
            }
        )
    }

    // 4. Practice & Retention
    item(key = "learn_practice_summary") {
        val style = LocalSanctuaryStyle.current
        val practice = snapshot.practiceSummary
        val learnPal = style.categoryPalette("learning")
        CairnCard(borderColor = learnPal.border) {
            CairnSectionTitle(
                title = "Practice & Retention",
                subtitle = "Assessments, scenarios, active recall, spaced repetition & real-world evidence",
                categoryKey = "learning",
                icon = CairnIcons.RefreshCw,
                badgeText = if (practice.totalDueNow > 0) "${practice.totalDueNow} due" else "Caught up"
            )
            CairnSunkenBox {
                Text(
                    text = "Due now: Personal Dev (${practice.pdDueReviews}) · English (${practice.englishDueReviews}) · Feynman Recall (${practice.feynmanDueRecall})",
                    style = MaterialTheme.typography.bodySmall,
                    color = style.text
                )
                Text(
                    text = "Scenarios completed: ${practice.pdCompletedScenarios}/${practice.pdTotalScenarios} · Applied real-world logs: ${practice.pdAppliedChallenges}. Keyword quizzes verify recall, not real-world competence.",
                    style = MaterialTheme.typography.labelSmall,
                    color = style.text2
                )
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CairnPrimaryButton(onClick = { onSelectSection(LearnSection.PRACTICE) }) {
                    Text("Open Practice")
                }
                CairnSecondaryButton(onClick = { onOpenPersonalDev("scenarios", null, null, null) }) {
                    Text("Scenarios")
                }
                CairnSecondaryButton(onClick = { onNavigateGrowth(GrowthHub.RECALL) }) {
                    Text("Feynman Recall")
                }
            }
        }
    }

    // 5. Learning Library & Discovery + cross-links
    item(key = "learn_library_summary") {
        val style = LocalSanctuaryStyle.current
        val systemsPal = style.categoryPalette("systems")
        CairnCard(borderColor = systemsPal.border) {
            CairnSectionTitle(
                title = "Learning Library & Discovery",
                subtitle = "Books, courses, .clx packs, videos, explorations & saved learning notes",
                categoryKey = "deep-work",
                icon = CairnIcons.Layers
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CairnTagBadge(text = "${snapshot.booksCount} Books")
                CairnTagBadge(text = "${snapshot.coursesCount} Courses")
                CairnTagBadge(text = "${snapshot.clxPackagesCount} .clx Packs")
                CairnTagBadge(text = "${snapshot.videosCount} Videos")
                CairnTagBadge(text = "${snapshot.explorationsCount} Explorations")
                CairnTagBadge(text = "${snapshot.savedLearnedCount} Saved Notes")
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CairnPrimaryButton(onClick = { onSelectSection(LearnSection.LIBRARY) }) {
                    Text("Browse Library")
                }
                CairnSecondaryButton(onClick = { onNavigateGrowth(GrowthHub.LIBRARY) }) {
                    Text("Manage Library")
                }
                CairnSecondaryButton(onClick = { onNavigate(SanctuaryRoute.PLAN) }) {
                    Text("Plan Study Time")
                }
                CairnSecondaryButton(onClick = { onNavigate(SanctuaryRoute.TIME_BLOCK) }) {
                    Text("Schedule Block")
                }
                CairnSecondaryButton(onClick = onOpenFieldbook) {
                    Text("Fieldbook")
                }
                CairnSecondaryButton(onClick = { onNavigateGrowth(GrowthHub.THINGS_LEARNED) }) {
                    Text("Things I Learned")
                }
                CairnSecondaryButton(onClick = { onNavigateGrowth(GrowthHub.MINDMAP) }) {
                    Text("Mind Map")
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
fun LazyListScope.learnDomainsSection(
    snapshot: LearnWorkspaceSnapshot,
    expandedDomainId: String?,
    onToggleExpand: (String) -> Unit,
    onOpenPersonalDev: (mode: String?, domainId: String?, lessonId: String?, scenarioId: String?) -> Unit
) {
    item(key = "learn_domains_depth_banner") {
        val style = LocalSanctuaryStyle.current
        val report = snapshot.curriculumReport
        CairnCard(borderColor = style.lineStrong) {
            CairnSectionTitle(
                title = "Curriculum Depth & Honesty",
                subtitle = "${report.totalDomains} domains · ${report.totalLessons} lessons (${report.coreLessons} core, ${report.optionalLessons} optional) · ${report.totalScenarios} scenarios",
                categoryKey = "learning",
                icon = CairnIcons.Shield,
                badgeText = if (report.hasAdvancedContent) "Advanced ready" else "No Advanced Yet"
            )
            Text(
                text = report.coverageNote,
                style = MaterialTheme.typography.bodySmall,
                color = style.text2
            )
        }
    }

    items(snapshot.domainDetails, key = { "detail_${it.snapshot.domain.id}" }) { detail ->
        LearnDomainDetailCard(
            detail = detail,
            expanded = expandedDomainId == detail.snapshot.domain.id,
            onToggleExpand = { onToggleExpand(detail.snapshot.domain.id) },
            onOpenPersonalDev = onOpenPersonalDev
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
fun LazyListScope.learnPracticeSection(
    snapshot: LearnWorkspaceSnapshot,
    onOpenPersonalDev: (mode: String?, domainId: String?, lessonId: String?, scenarioId: String?) -> Unit,
    onOpenEnglish: (mode: String?, lessonId: String?, scenarioId: String?) -> Unit,
    onOpenMoneyLearn: () -> Unit,
    onNavigateGrowth: (GrowthHub) -> Unit
) {
    val practice = snapshot.practiceSummary

    item(key = "learn_practice_honesty") {
        val style = LocalSanctuaryStyle.current
        CairnCard(borderColor = style.lineStrong) {
            CairnSectionTitle(
                title = "Practice & Retention",
                subtitle = "Uses existing spaced-recall & curriculum queues (zero duplicate SM-2 stores)",
                categoryKey = "learning",
                icon = CairnIcons.Award
            )
            Text(
                text = "Knowledge checks and keyword quizzes verify recall only. Real-world competence requires scenario practice, teach-back explanations, and repeated applied logs.",
                style = MaterialTheme.typography.bodySmall,
                color = style.text2
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CairnStatPill(
                    label = "Total Due",
                    value = "${practice.totalDueNow}",
                    categoryKey = if (practice.totalDueNow > 0) "health" else "rest",
                    icon = CairnIcons.RefreshCw,
                    modifier = Modifier.weight(1f)
                )
                CairnStatPill(
                    label = "Applied Logs",
                    value = "${practice.pdAppliedChallenges}",
                    categoryKey = "body",
                    icon = CairnIcons.CheckCircle2,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }

    item(key = "learn_practice_actions") {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            LearnActionCard(
                title = "Personal Development Review Queue",
                subtitle = if (practice.pdDueReviews > 0) {
                    "${practice.pdDueReviews} due total · daily review cap shows ${practice.pdCappedDueReviews}"
                } else {
                    "No Personal Development reviews due right now"
                },
                badge = "${practice.pdDueReviews} due",
                icon = CairnIcons.Brain,
                categoryKey = "learning",
                actionLabel = "Start Review",
                onAction = { onOpenPersonalDev("review", null, null, null) }
            )
            LearnActionCard(
                title = "Scenario Practice",
                subtitle = "${practice.pdCompletedScenarios}/${practice.pdTotalScenarios} scenarios completed across 6 domains",
                badge = "${practice.pdCompletedScenarios}/${practice.pdTotalScenarios}",
                icon = CairnIcons.Target,
                categoryKey = "relationships",
                actionLabel = "Practice Scenarios",
                onAction = { onOpenPersonalDev("scenarios", null, null, null) }
            )
            LearnActionCard(
                title = "Active Recall & Feynman Teach-Back",
                subtitle = if (practice.feynmanDueRecall > 0) {
                    "${practice.feynmanDueRecall} of ${practice.feynmanTotalItems} saved card(s) due today"
                } else {
                    "${practice.feynmanTotalItems} saved card(s) · all caught up"
                },
                badge = if (practice.feynmanDueRecall > 0) "${practice.feynmanDueRecall} due" else "Caught up",
                icon = CairnIcons.Sparkles,
                categoryKey = "learning",
                actionLabel = "Open Recall",
                onAction = { onNavigateGrowth(GrowthHub.RECALL) }
            )
            LearnActionCard(
                title = "English Review & Speaking Drills",
                subtitle = "${practice.englishDueReviews} due review item(s) · ${practice.englishSpeakingSessions} speaking session(s) logged",
                badge = "${practice.englishDueReviews} due",
                icon = CairnIcons.BookOpen,
                categoryKey = "relationships",
                actionLabel = "Open Review",
                secondaryLabel = "Speaking Drills",
                onAction = { onOpenEnglish("review", null, null) },
                onSecondary = { onOpenEnglish("speaking", null, null) }
            )
            LearnActionCard(
                title = "Financial Literacy Exercises",
                subtitle = "${snapshot.moneyLessonsDone}/${snapshot.moneyLessonsTotal} literacy lessons passed across ${snapshot.moneyTracksCount} tracks (ledger stays in You → Money)",
                badge = "${snapshot.moneyLessonsDone}/${snapshot.moneyLessonsTotal}",
                icon = CairnIcons.Coins,
                categoryKey = "systems",
                actionLabel = "Open Literacy",
                onAction = onOpenMoneyLearn
            )
            LearnActionCard(
                title = "Practical Exercises & Applied Evidence",
                subtitle = "${practice.pdAppliedChallenges} real-world applied challenge(s) logged. Complete lessons & log real attempts inside Personal Development.",
                badge = "${practice.pdAppliedChallenges} logged",
                icon = CairnIcons.CheckCircle2,
                categoryKey = "body",
                actionLabel = "Open Domains",
                onAction = { onOpenPersonalDev("domains", null, null, null) }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
fun LazyListScope.learnLibrarySection(
    snapshot: LearnWorkspaceSnapshot,
    query: String,
    onQueryChange: (String) -> Unit,
    typeFilter: LearnLibraryTypeFilter,
    onTypeFilterChange: (LearnLibraryTypeFilter) -> Unit,
    completionFilter: LearnCompletionFilter,
    onCompletionFilterChange: (LearnCompletionFilter) -> Unit,
    topicFilter: String?,
    onTopicFilterChange: (String?) -> Unit,
    difficultyFilter: String?,
    onDifficultyFilterChange: (String?) -> Unit,
    domainFilter: String?,
    onDomainFilterChange: (String?) -> Unit,
    onClearFilters: () -> Unit,
    onNavigateGrowth: (GrowthHub) -> Unit,
    onOpenResourceCapture: () -> Unit = {},
    curatedLibrary: CuratedLibraryState? = null,
    viewModel: SanctuaryViewModel? = null
) {
    val availableDomains = snapshot.libraryItems.mapNotNull { it.linkedDomainId }.distinct().sorted()
    val filtered = LearnWorkspaceEngine.filterLibraryItems(
        items = snapshot.libraryItems,
        typeFilter = typeFilter,
        topicFilter = topicFilter,
        difficultyFilter = difficultyFilter,
        domainFilter = domainFilter,
        completionFilter = completionFilter,
        query = query
    )

    item(key = "learn_library_filters") {
        val style = LocalSanctuaryStyle.current
        var moreFiltersExpanded by rememberSaveable { mutableStateOf(false) }
        val activeMoreCount = (if (completionFilter != LearnCompletionFilter.ALL) 1 else 0) +
            (if (topicFilter != null) 1 else 0) +
            (if (difficultyFilter != null) 1 else 0) +
            (if (domainFilter != null) 1 else 0)
        CairnCard {
            CairnSearchField(
                query = query,
                onQueryChange = onQueryChange,
                placeholder = "Search books, courses, .clx packs, videos…"
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                LearnLibraryTypeFilter.entries.forEach { t ->
                    CairnSelectChip(
                        label = t.label,
                        selected = typeFilter == t,
                        onClick = { onTypeFilterChange(t) },
                        isEmberHighlight = typeFilter == t
                    )
                }
            }
            if (moreFiltersExpanded) {
                CairnSunkenBox {
                    Text(
                        text = "Completion",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text2
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        LearnCompletionFilter.entries.forEach { c ->
                            CairnSelectChip(
                                label = c.label,
                                selected = completionFilter == c,
                                onClick = { onCompletionFilterChange(c) }
                            )
                        }
                    }
                    if (snapshot.availableTopics.isNotEmpty()) {
                        Text(
                            text = "Topic",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = style.text2
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            CairnSelectChip(
                                label = "All",
                                selected = topicFilter == null,
                                onClick = { onTopicFilterChange(null) }
                            )
                            snapshot.availableTopics.forEach { topic ->
                                CairnSelectChip(
                                    label = topic,
                                    selected = topicFilter == topic,
                                    onClick = { onTopicFilterChange(if (topicFilter == topic) null else topic) }
                                )
                            }
                        }
                    }
                    if (snapshot.availableDifficulties.isNotEmpty()) {
                        Text(
                            text = "Difficulty",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = style.text2
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            CairnSelectChip(
                                label = "All",
                                selected = difficultyFilter == null,
                                onClick = { onDifficultyFilterChange(null) }
                            )
                            snapshot.availableDifficulties.forEach { diff ->
                                CairnSelectChip(
                                    label = diff.replaceFirstChar { it.uppercase() },
                                    selected = difficultyFilter == diff,
                                    onClick = { onDifficultyFilterChange(if (difficultyFilter == diff) null else diff) }
                                )
                            }
                        }
                    }
                    if (availableDomains.isNotEmpty()) {
                        Text(
                            text = "Learning Domain",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = style.text2
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            CairnSelectChip(
                                label = "All",
                                selected = domainFilter == null,
                                onClick = { onDomainFilterChange(null) }
                            )
                            availableDomains.forEach { domId ->
                                val domTitle = snapshot.domainDetails
                                    .firstOrNull { it.snapshot.domain.id == domId }
                                    ?.snapshot?.domain?.shortTitle ?: domId
                                CairnSelectChip(
                                    label = domTitle,
                                    selected = domainFilter == domId,
                                    onClick = { onDomainFilterChange(if (domainFilter == domId) null else domId) }
                                )
                            }
                        }
                    }
                }
            }
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Showing ${filtered.size} of ${snapshot.libraryItems.size} item(s)",
                    style = MaterialTheme.typography.labelSmall,
                    color = style.text2
                )
                CairnSelectChip(
                    label = if (activeMoreCount > 0) "More filters ($activeMoreCount)" else if (moreFiltersExpanded) "Hide filters" else "More filters",
                    selected = moreFiltersExpanded || activeMoreCount > 0,
                    onClick = { moreFiltersExpanded = !moreFiltersExpanded }
                )
                CairnPrimaryButton(onClick = onOpenResourceCapture) {
                    Text("Add / Import Resource")
                }
                if (query.isNotBlank() || typeFilter != LearnLibraryTypeFilter.ALL || activeMoreCount > 0) {
                    CairnSecondaryButton(onClick = onClearFilters) {
                        Text("Clear Filters")
                    }
                }
            }
        }
    }

    val allCuratedResources = curatedLibrary?.resources.orEmpty()
    val allCuratedPacks = curatedLibrary?.researchPacks.orEmpty().filterNot { it.archived }
    val activeCuratedResources = allCuratedResources.filterNot { it.archived }
    val capturedPacks = allCuratedPacks
    val capturedResources = activeCuratedResources

    if ((allCuratedPacks.isNotEmpty() || activeCuratedResources.isNotEmpty()) && viewModel != null) {
        item(key = "learn_research_discovery_panel") {
            val style = LocalSanctuaryStyle.current
            var selectedTabId by rememberSaveable { mutableStateOf(ResearchDiscoveryTab.RECENT.id) }
            var filtersExpanded by rememberSaveable { mutableStateOf(false) }
            var statusFilter by rememberSaveable { mutableStateOf<String?>(null) }
            var roleFilter by rememberSaveable { mutableStateOf<String?>(null) }
            var brokenOnly by rememberSaveable { mutableStateOf(false) }

            val activeTab = ResearchDiscoveryTab.entries.firstOrNull { it.id == selectedTabId }
                ?: ResearchDiscoveryTab.RECENT
            val filters = ResearchDiscoveryFilters(
                query = query,
                status = statusFilter,
                sourceRole = roleFilter,
                onlyBrokenLinks = brokenOnly
            )
            val resourcesById = allCuratedResources.associateBy { it.id }
            val reviewCount = activeCuratedResources.count { it.classification?.status == "needs_review" }

            // Privacy boundary: Learn summaries strictly exclude private userNotes from search indexing.
            val filteredResources = ResearchDiscoveryEngine.filterCuratedResources(
                resources = allCuratedResources,
                packs = allCuratedPacks,
                filters = filters,
                includeArchived = false,
                includePrivateNotes = false
            )
            val tabResources = ResearchDiscoveryEngine.getResourcesForTab(filteredResources, activeTab)
            val filteredPacks = ResearchDiscoveryEngine.filterResearchPacks(allCuratedPacks, filters, resourcesById)
            val topicGroups = ResearchDiscoveryEngine.computeTopicGroups(filteredResources)

            CairnCard(borderColor = style.line) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Research & Resources (${activeCuratedResources.size} saved · ${allCuratedPacks.size} packs)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = style.text
                        )
                        Text(
                            text = "Shared canonical store with Vault. Private notes stay hidden until revealed.",
                            style = MaterialTheme.typography.labelSmall,
                            color = style.text2
                        )
                    }
                    CairnSecondaryButton(
                        onClick = { filtersExpanded = !filtersExpanded },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        val fc = filters.activeCount()
                        Text(if (fc > 0) "Filters ($fc)" else if (filtersExpanded) "Hide" else "Filters")
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ResearchDiscoveryTab.entries.forEach { tab ->
                        val label = if (tab == ResearchDiscoveryTab.REVIEW_QUEUE && reviewCount > 0) {
                            "${tab.label} ($reviewCount)"
                        } else {
                            tab.label
                        }
                        CairnSelectChip(
                            label = label,
                            selected = activeTab == tab,
                            onClick = { selectedTabId = tab.id },
                            isEmberHighlight = activeTab == tab
                        )
                    }
                }

                if (filtersExpanded) {
                    CairnSunkenBox {
                        Text(
                            text = "Status & Source Role",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = style.text
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf("reading", "queued", "completed").forEach { st ->
                                CairnSelectChip(
                                    label = st,
                                    selected = statusFilter == st,
                                    onClick = { statusFilter = if (statusFilter == st) null else st }
                                )
                            }
                            listOf("primary", "secondary", "review", "documentation").forEach { role ->
                                CairnSelectChip(
                                    label = "role: $role",
                                    selected = roleFilter == role,
                                    onClick = { roleFilter = if (roleFilter == role) null else role }
                                )
                            }
                            CairnSelectChip(
                                label = "Broken links",
                                selected = brokenOnly,
                                onClick = { brokenOnly = !brokenOnly },
                                isEmberHighlight = brokenOnly
                            )
                            if (filters.activeCount() > 0) {
                                CairnSelectChip(
                                    label = "Reset",
                                    selected = false,
                                    onClick = {
                                        statusFilter = null
                                        roleFilter = null
                                        brokenOnly = false
                                    }
                                )
                            }
                        }
                    }
                }

                when (activeTab) {
                    ResearchDiscoveryTab.PACKS -> {
                        if (filteredPacks.isEmpty()) {
                            Text(
                                text = "No research packs match the current search or filters.",
                                style = MaterialTheme.typography.bodySmall,
                                color = style.text2
                            )
                        } else {
                            filteredPacks.forEach { pack ->
                                CuratedResearchPackSummaryCard(
                                    pack = pack,
                                    resources = allCuratedResources,
                                    onShowToast = { msg -> viewModel.showToast(msg) },
                                    onInspect = { viewModel.openResearchPackDetail(pack.id) }
                                )
                            }
                        }
                    }
                    ResearchDiscoveryTab.TOPICS -> {
                        if (topicGroups.isEmpty()) {
                            Text(
                                text = "No resources match the current search or filters.",
                                style = MaterialTheme.typography.bodySmall,
                                color = style.text2
                            )
                        } else {
                            topicGroups.forEach { group ->
                                CairnSunkenBox {
                                    Text(
                                        text = "${group.label} (${group.resourceIds.size})",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = style.text
                                    )
                                    group.resourceIds.take(5).forEach { rid ->
                                        val res = resourcesById[rid]
                                        if (res != null) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = 48.dp)
                                                    .clickable(role = Role.Button) {
                                                        viewModel.openCuratedResourceDetail(rid)
                                                    },
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = res.title,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = style.text,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                Text(
                                                    text = "Inspect",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = style.emberText,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    else -> {
                        if (tabResources.isEmpty()) {
                            Text(
                                text = if (activeTab == ResearchDiscoveryTab.REVIEW_QUEUE) {
                                    "Classification review queue is clear."
                                } else {
                                    "No resources match this discovery tab and filter selection."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = style.text2
                            )
                        } else {
                            tabResources.take(12).forEach { rec ->
                                CuratedCapturedResourceCard(
                                    record = rec,
                                    viewModel = viewModel,
                                    onInspect = { viewModel.openCuratedResourceDetail(rec.id) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (snapshot.libraryItems.isEmpty() && capturedPacks.isEmpty() && capturedResources.isEmpty()) {
        item(key = "learn_library_empty_all") {
            CairnEmptyState(
                title = "Your library is empty",
                message = "Import URLs, PDFs, Markdown research packs, or add books, courses, videos, .clx learning packs, explorations, or recall notes here.",
                icon = CairnIcons.Archive,
                categoryKey = "deep-work",
                action = {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CairnPrimaryButton(onClick = onOpenResourceCapture) {
                            Text("Add / Import Resource")
                        }
                        CairnSecondaryButton(onClick = { onNavigateGrowth(GrowthHub.LIBRARY) }) {
                            Text("Open Library Manager")
                        }
                    }
                }
            )
        }
    } else if (filtered.isEmpty() && capturedPacks.isEmpty() && capturedResources.isEmpty()) {
        item(key = "learn_library_empty_filtered") {
            CairnEmptyState(
                title = "No matching resources",
                message = "No resources match the current search and filter criteria.",
                icon = CairnIcons.Search,
                categoryKey = "rest",
                action = {
                    CairnSecondaryButton(onClick = onClearFilters) {
                        Text("Clear Filters")
                    }
                }
            )
        }
    } else if (filtered.isNotEmpty()) {
        items(filtered, key = { it.id }) { entry ->
            LearnLibraryResourceCard(
                entry = entry,
                onOpen = {
                    when (entry.type) {
                        LearnLibraryTypeFilter.EXPLORATION -> onNavigateGrowth(GrowthHub.EXPLORATION)
                        LearnLibraryTypeFilter.SAVED -> onNavigateGrowth(GrowthHub.RECALL)
                        else -> onNavigateGrowth(GrowthHub.LIBRARY)
                    }
                }
            )
        }
    }
}

@Composable
private fun LearnAreaHeading(
    title: String,
    subtitle: String? = null
) {
    val style = LocalSanctuaryStyle.current
    Column(
        modifier = Modifier.padding(top = 6.dp),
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
private fun LearnContinueCard(
    item: LearnContinueItem,
    onClick: () -> Unit
) {
    val style = LocalSanctuaryStyle.current
    val pal = style.categoryPalette(
        when (item.kind) {
            LearnContinueKind.MONEY_LESSON -> "systems"
            LearnContinueKind.ENGLISH_LESSON,
            LearnContinueKind.PERSONAL_DEV_SCENARIO -> "relationships"
            LearnContinueKind.BOOK,
            LearnContinueKind.COURSE_LESSON,
            LearnContinueKind.CLX_UNIT -> "deep-work"
            else -> "learning"
        }
    )
    CairnCard(borderColor = pal.border) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f).padding(end = 10.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                CairnTagBadge(
                    text = item.sourceLabel,
                    tint = pal.ink,
                    background = pal.soft,
                    border = pal.border
                )
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = item.subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = style.text2,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            CairnPrimaryButton(onClick = onClick) {
                Text(item.actionLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun LearnCategoryRow(
    entry: LearnCategoryEntry,
    onClick: () -> Unit
) {
    val style = LocalSanctuaryStyle.current
    val pal = style.categoryPalette(entry.categoryKey)
    val icon = when (entry.id) {
        "cat_psych" -> CairnIcons.Brain
        "cat_social" -> CairnIcons.Compass
        "cat_comm" -> CairnIcons.Play
        "cat_critical" -> CairnIcons.Target
        "cat_emotion" -> CairnIcons.Sparkles
        "cat_habits" -> CairnIcons.Clock
        "cat_finlit" -> CairnIcons.Coins
        "cat_english" -> CairnIcons.BookOpen
        "cat_general" -> CairnIcons.Lightbulb
        else -> CairnIcons.Layers
    }
    Surface(
        shape = RoundedCornerShape(style.controlCorner),
        color = style.surface,
        border = BorderStroke(1.dp, style.line),
        tonalElevation = 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 58.dp)
            .clickable(role = Role.Button, onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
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
                    text = entry.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = entry.subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = style.text2,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            CairnTagBadge(
                text = entry.countLabel,
                tint = pal.ink,
                background = pal.soft,
                border = pal.border
            )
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
private fun LearnDomainDetailCard(
    detail: LearnDomainDetail,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onOpenPersonalDev: (mode: String?, domainId: String?, lessonId: String?, scenarioId: String?) -> Unit
) {
    val style = LocalSanctuaryStyle.current
    val snap = detail.snapshot
    val ev = detail.evidenceCounts
    val pal = style.categoryPalette(snap.domain.categoryKey)
    val ratio = if (ev.lessonsTotal > 0) ev.lessonsCompleted.toFloat() / ev.lessonsTotal.toFloat() else 0f

    CairnCard(borderColor = pal.border) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clickable(role = Role.Button, onClick = onToggleExpand),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f).padding(end = 8.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "${snap.domain.code}. ${snap.domain.title}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text
                )
                Text(
                    text = snap.domain.subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = style.text2,
                    maxLines = if (expanded) 4 else 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = if (expanded) CairnIcons.ChevronUp else CairnIcons.ChevronDown,
                contentDescription = if (expanded) "Collapse domain details" else "Expand domain details",
                tint = style.text2,
                modifier = Modifier.size(20.dp)
            )
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            CairnTagBadge(text = detail.levelLabel, tint = pal.ink, background = pal.soft, border = pal.border)
            CairnTagBadge(text = "${detail.validatedCount} validated · ${detail.frameworkCount} frameworks")
            if (detail.needsValidationCount > 0) {
                CairnTagBadge(text = "${detail.needsValidationCount} needs validation")
            }
        }

        CairnProgressTrack(
            progress = ratio,
            categoryKey = snap.domain.categoryKey,
            indicatorColor = pal.ink,
            contentDescriptionText = "${ev.lessonsCompleted} of ${ev.lessonsTotal} lessons completed in ${snap.domain.title}"
        )

        if (expanded) {
            CairnSunkenBox {
                Text(
                    text = "Purpose",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text
                )
                Text(
                    text = snap.domain.whyItMatters,
                    style = MaterialTheme.typography.bodySmall,
                    color = style.text2
                )
                if (detail.availableStages.isNotEmpty()) {
                    Text(
                        text = "Stages & Objectives",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                    detail.availableStages.forEach { stage ->
                        Text(
                            text = "• $stage",
                            style = MaterialTheme.typography.labelSmall,
                            color = style.text2
                        )
                    }
                }
                Text(
                    text = "Evidence Breakdown (kept separate)",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text,
                    modifier = Modifier.padding(top = 4.dp)
                )
                Text(
                    text = "Lessons: ${ev.lessonsCompleted}/${ev.lessonsTotal} · Exercise attempts: ${ev.exercisesAttempted} (${ev.exercisesPassed} passed) · Scenarios: ${ev.scenariosCompleted}/${ev.scenariosTotal} · Reflections: ${ev.reflectionsLogged} · Real-world applied: ${ev.realWorldApplied} · Recall resolved: ${ev.recallItemsResolved}",
                    style = MaterialTheme.typography.labelSmall,
                    color = style.text2
                )
                if (!snap.domain.nonClinicalDisclaimer.isNullOrBlank()) {
                    Text(
                        text = snap.domain.nonClinicalDisclaimer,
                        style = MaterialTheme.typography.labelSmall,
                        color = style.text3,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
                if (!snap.englishStudioBridgeNote.isNullOrBlank()) {
                    Text(
                        text = snap.englishStudioBridgeNote,
                        style = MaterialTheme.typography.labelSmall,
                        color = pal.ink,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val targetLessonId = detail.inProgressLessonId ?: snap.nextLesson?.id
            if (targetLessonId != null) {
                CairnPrimaryButton(
                    onClick = { onOpenPersonalDev("lesson", snap.domain.id, targetLessonId, null) }
                ) {
                    Text(if (detail.inProgressLessonId != null) "Resume Lesson" else "Start Next Lesson")
                }
            }
            CairnSecondaryButton(
                onClick = { onOpenPersonalDev("path", snap.domain.id, null, null) }
            ) {
                Text("Open Path")
            }
            CairnSecondaryButton(
                onClick = { onOpenPersonalDev("scenarios", snap.domain.id, null, null) }
            ) {
                Text("Scenarios (${ev.scenariosCompleted}/${ev.scenariosTotal})")
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LearnActionCard(
    title: String,
    subtitle: String,
    badge: String,
    icon: ImageVector,
    categoryKey: String,
    actionLabel: String,
    onAction: () -> Unit,
    secondaryLabel: String? = null,
    onSecondary: (() -> Unit)? = null
) {
    val style = LocalSanctuaryStyle.current
    val pal = style.categoryPalette(categoryKey)
    CairnCard(borderColor = style.line) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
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
                    color = style.text
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = style.text2
                )
            }
            CairnTagBadge(text = badge, tint = pal.ink, background = pal.soft, border = pal.border)
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CairnPrimaryButton(onClick = onAction) {
                Text(actionLabel)
            }
            if (secondaryLabel != null && onSecondary != null) {
                CairnSecondaryButton(onClick = onSecondary) {
                    Text(secondaryLabel)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LearnLibraryResourceCard(
    entry: LearnLibraryResourceEntry,
    onOpen: () -> Unit
) {
    val style = LocalSanctuaryStyle.current
    val context = LocalContext.current
    val pal = style.categoryPalette(
        when (entry.type) {
            LearnLibraryTypeFilter.EXPLORATION -> "joy"
            LearnLibraryTypeFilter.SAVED -> "learning"
            else -> "deep-work"
        }
    )
    CairnCard(borderColor = style.line) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(
                modifier = Modifier.weight(1f).padding(end = 8.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = entry.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = entry.subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = style.text2,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            CairnTagBadge(
                text = entry.type.label,
                tint = pal.ink,
                background = pal.soft,
                border = pal.border
            )
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            CairnTagBadge(text = entry.topic)
            if (!entry.difficulty.isNullOrBlank()) {
                CairnTagBadge(text = entry.difficulty.replaceFirstChar { it.uppercase() })
            }
            CairnTagBadge(text = entry.progressLabel)
            if (entry.isSeededSample) {
                CairnTagBadge(text = "Sample", isEmber = true)
            }
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CairnSecondaryButton(onClick = onOpen) {
                Text("Open")
            }
            if (entry.externalUrl != null) {
                CairnSecondaryButton(
                    onClick = {
                        val opened = SafeExternalLinkPolicy.openSafeHttpUrl(context, entry.externalUrl)
                        if (!opened) {
                            Toast.makeText(context, "Unable to open this external link safely.", Toast.LENGTH_SHORT).show()
                        }
                    }
                ) {
                    Text("Open Link")
                }
            }
        }
    }
}
