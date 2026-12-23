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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.selfcarehero.nativeapp.domain.DateTimeUtils
import com.selfcarehero.nativeapp.domain.LearnCompletionFilter
import com.selfcarehero.nativeapp.domain.LearnLibraryTypeFilter
import com.selfcarehero.nativeapp.domain.LearnSection
import com.selfcarehero.nativeapp.domain.LearnWorkspaceEngine
import com.selfcarehero.nativeapp.ui.GrowthHub
import com.selfcarehero.nativeapp.ui.SanctuaryRoute
import com.selfcarehero.nativeapp.ui.SanctuaryViewModel
import com.selfcarehero.nativeapp.ui.components.CairnCard
import com.selfcarehero.nativeapp.ui.components.CairnSelectChip
import com.selfcarehero.nativeapp.ui.openEnglishStudio
import com.selfcarehero.nativeapp.ui.openLearningEcosystem
import com.selfcarehero.nativeapp.ui.openMoneyPillar
import com.selfcarehero.nativeapp.ui.theme.LocalSanctuaryStyle

/**
 * Reconstructed Learn workspace coordinating existing canonical learning engines:
 * - Continue Learning (real saved work only; never fabricates an active lesson/pathway)
 * - Personal Development & Psychology (6 domains + honest depth/evidence disclosure)
 * - Learning Categories (10 categories; Money ledger remains in You -> Money)
 * - Practice & Retention (existing review queues, scenarios, Feynman recall, speaking drills)
 * - Learning Library & Discovery (metadata-backed filters over real books/courses/.clx/videos/explorations/notes)
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LearnHubScreen(
    viewModel: SanctuaryViewModel,
    onNavigate: (SanctuaryRoute) -> Unit,
    onNavigateGrowth: (GrowthHub) -> Unit
) {
    val style = LocalSanctuaryStyle.current
    val appState by viewModel.appState.collectAsState()
    val isStateLoading by viewModel.isStateLoading.collectAsState()
    val stateLoadError by viewModel.stateLoadError.collectAsState()

    var todayStr by rememberSaveable { mutableStateOf(DateTimeUtils.todayStr()) }
    var activeSectionId by rememberSaveable { mutableStateOf(LearnSection.OVERVIEW.id) }
    var expandedDomainId by rememberSaveable { mutableStateOf<String?>(null) }

    var libraryQuery by rememberSaveable { mutableStateOf("") }
    var libraryTypeId by rememberSaveable { mutableStateOf(LearnLibraryTypeFilter.ALL.id) }
    var libraryCompletionId by rememberSaveable { mutableStateOf(LearnCompletionFilter.ALL.id) }
    var libraryTopic by rememberSaveable { mutableStateOf<String?>(null) }
    var libraryDifficulty by rememberSaveable { mutableStateOf<String?>(null) }
    var libraryDomainId by rememberSaveable { mutableStateOf<String?>(null) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        val freshToday = DateTimeUtils.todayStr()
        if (freshToday != todayStr) {
            todayStr = freshToday
        }
    }

    val activeSection = LearnSection.entries.firstOrNull { it.id == activeSectionId } ?: LearnSection.OVERVIEW
    val libraryType = LearnLibraryTypeFilter.entries.firstOrNull { it.id == libraryTypeId } ?: LearnLibraryTypeFilter.ALL
    val libraryCompletion = LearnCompletionFilter.entries.firstOrNull { it.id == libraryCompletionId } ?: LearnCompletionFilter.ALL

    val snapshot = remember(appState, todayStr) {
        LearnWorkspaceEngine.buildSnapshot(state = appState, todayStr = todayStr)
    }

    if (isStateLoading && !snapshot.hasRealSavedProgress && snapshot.libraryItems.isEmpty()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            CircularProgressIndicator(color = style.ember)
            Text(
                text = "Loading your learning workspace…",
                style = MaterialTheme.typography.bodyMedium,
                color = style.text2,
                modifier = Modifier.padding(top = 12.dp)
            )
        }
        return
    }

    val openPersonalDev: (String?, String?, String?, String?) -> Unit = { mode, domainId, lessonId, scenarioId ->
        viewModel.openLearningEcosystem(
            mode = mode,
            domainId = domainId,
            lessonId = lessonId,
            scenarioId = scenarioId
        )
    }
    val openEnglish: (String?, String?, String?) -> Unit = { mode, lessonId, scenarioId ->
        viewModel.openEnglishStudio(
            mode = mode,
            lessonId = lessonId,
            scenarioId = scenarioId
        )
    }
    val openMoneyLearn: () -> Unit = {
        viewModel.openMoneyPillar(tab = "learn")
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (!stateLoadError.isNullOrBlank()) {
            item(key = "learn_load_error") {
                CairnCard(borderColor = style.danger.copy(alpha = 0.55f)) {
                    Text(
                        text = "State load warning",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = style.danger
                    )
                    Text(
                        text = stateLoadError.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = style.text2
                    )
                }
            }
        }

        item(key = "learn_header_sections") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Learn Workspace",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        text = todayStr,
                        style = MaterialTheme.typography.labelMedium,
                        color = style.text3
                    )
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    LearnSection.entries.forEach { section ->
                        CairnSelectChip(
                            label = section.label,
                            selected = activeSection == section,
                            onClick = { activeSectionId = section.id },
                            isEmberHighlight = activeSection == section
                        )
                    }
                }
            }
        }

        when (activeSection) {
            LearnSection.OVERVIEW -> learnOverviewSection(
                snapshot = snapshot,
                onSelectSection = { activeSectionId = it.id },
                onOpenPersonalDev = openPersonalDev,
                onOpenEnglish = openEnglish,
                onOpenMoneyLearn = openMoneyLearn,
                onNavigate = onNavigate,
                onNavigateGrowth = onNavigateGrowth,
                onSelectLibraryType = { libraryTypeId = it.id }
            )

            LearnSection.DOMAINS -> learnDomainsSection(
                snapshot = snapshot,
                expandedDomainId = expandedDomainId,
                onToggleExpand = { id -> expandedDomainId = if (expandedDomainId == id) null else id },
                onOpenPersonalDev = openPersonalDev
            )

            LearnSection.PRACTICE -> learnPracticeSection(
                snapshot = snapshot,
                onOpenPersonalDev = openPersonalDev,
                onOpenEnglish = openEnglish,
                onOpenMoneyLearn = openMoneyLearn,
                onNavigateGrowth = onNavigateGrowth
            )

            LearnSection.LIBRARY -> learnLibrarySection(
                snapshot = snapshot,
                query = libraryQuery,
                onQueryChange = { libraryQuery = it },
                typeFilter = libraryType,
                onTypeFilterChange = { libraryTypeId = it.id },
                completionFilter = libraryCompletion,
                onCompletionFilterChange = { libraryCompletionId = it.id },
                topicFilter = libraryTopic,
                onTopicFilterChange = { libraryTopic = it },
                difficultyFilter = libraryDifficulty,
                onDifficultyFilterChange = { libraryDifficulty = it },
                domainFilter = libraryDomainId,
                onDomainFilterChange = { libraryDomainId = it },
                onClearFilters = {
                    libraryQuery = ""
                    libraryTypeId = LearnLibraryTypeFilter.ALL.id
                    libraryCompletionId = LearnCompletionFilter.ALL.id
                    libraryTopic = null
                    libraryDifficulty = null
                    libraryDomainId = null
                },
                onNavigateGrowth = onNavigateGrowth
            )
        }
    }
}
