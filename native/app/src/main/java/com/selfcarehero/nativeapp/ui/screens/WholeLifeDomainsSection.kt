package com.selfcarehero.nativeapp.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.PersonalDevelopmentCurriculumCatalog
import com.selfcarehero.nativeapp.domain.ToolkitTab
import com.selfcarehero.nativeapp.domain.WholeLifeDomainEngine
import com.selfcarehero.nativeapp.domain.WholeLifeExerciseResult
import com.selfcarehero.nativeapp.ui.GrowthHub
import com.selfcarehero.nativeapp.ui.SanctuaryRoute
import com.selfcarehero.nativeapp.ui.SanctuaryViewModel
import com.selfcarehero.nativeapp.ui.components.CairnCard
import com.selfcarehero.nativeapp.ui.components.CairnIcons
import com.selfcarehero.nativeapp.ui.components.CairnPrimaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSecondaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSectionTitle
import com.selfcarehero.nativeapp.ui.components.CairnSelectChip
import com.selfcarehero.nativeapp.ui.components.CairnStatPill
import com.selfcarehero.nativeapp.ui.components.CairnSunkenBox
import com.selfcarehero.nativeapp.ui.components.CairnTagBadge
import com.selfcarehero.nativeapp.ui.logWholeLifePracticalAction
import com.selfcarehero.nativeapp.ui.openEnglishStudio
import com.selfcarehero.nativeapp.ui.openLearningEcosystem
import com.selfcarehero.nativeapp.ui.openLifeToolkit
import com.selfcarehero.nativeapp.ui.openMoneyPillar
import com.selfcarehero.nativeapp.ui.saveWholeLifeLessonToRecall
import com.selfcarehero.nativeapp.ui.scheduleWholeLifeDomainBlock
import com.selfcarehero.nativeapp.ui.selectWholeLifeDomain
import com.selfcarehero.nativeapp.ui.submitWholeLifeExercise
import com.selfcarehero.nativeapp.ui.theme.CairnMonoFamily
import com.selfcarehero.nativeapp.ui.theme.LocalSanctuaryStyle
import com.selfcarehero.nativeapp.ui.toggleWholeLifeLesson
import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.semantics.Role

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WholeLifeDomainsSection(
    appState: AppState,
    viewModel: SanctuaryViewModel,
    onNavigate: (SanctuaryRoute) -> Unit
) {
    val style = LocalSanctuaryStyle.current
    val progress = remember(appState.wholeLifeProgress) {
        WholeLifeDomainEngine.sanitizeState(appState.wholeLifeProgress)
    }
    val summary = remember(
        appState.wholeLifeProgress,
        appState.connectedDomains,
        appState.roadmapGoals,
        appState.connectedGoals,
        appState.timeBlocks,
        appState.connectedTimeBlocks
    ) {
        WholeLifeDomainEngine.computePortfolioSummary(appState, System.currentTimeMillis())
    }

    var pillarFilter by rememberSaveable { mutableStateOf("all") }
    var selectedChoice by rememberSaveable(progress.activeDomainId) { mutableIntStateOf(0) }
    var quizFeedback by remember(progress.activeDomainId) { mutableStateOf<WholeLifeExerciseResult?>(null) }

    val visibleDomains = remember(summary, pillarFilter) {
        if (pillarFilter == "all") summary.domains
        else summary.domains.filter { it.domain.pillarGroup == pillarFilter }
    }
    val activeReadiness = remember(summary, progress.activeDomainId) {
        summary.domains.firstOrNull { it.domain.id == progress.activeDomainId } ?: summary.domains.first()
    }
    val dom = activeReadiness.domain

    CairnCard(borderColor = style.lineStrong) {
        CairnSectionTitle(
            title = "Whole-Life 16-Domain Atlas",
            subtitle = "Demonstrated learning, scenario checks, applied reps & completed outcomes (self-reports tracked separately)",
            categoryKey = "learning",
            icon = CairnIcons.Sparkles,
            badgeText = "${summary.avgEvidenceIndexPct}% Evidence"
        )

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CairnStatPill(
                label = "Lessons",
                value = "${summary.completedLessonsCount}/${summary.totalLessonsCount}",
                categoryKey = "learning"
            )
            CairnStatPill(
                label = "Checks",
                value = "${summary.masteredExercisesCount}/16",
                categoryKey = "deep-work"
            )
            CairnStatPill(
                label = "Evidence-Backed",
                value = "${summary.evidenceBackedDomainsCount}/16",
                categoryKey = "health"
            )
            CairnStatPill(
                label = "Strongest",
                value = summary.strongestDomain?.domain?.shortTitle ?: "None yet",
                categoryKey = "relationships"
            )
        }

        // Pillar Filter Chips
        val filters = remember {
            listOf(
                "all" to "All 16",
                "body" to "Body & Energy",
                "mind" to "Mind & People",
                "craft" to "Craft, Money & AI",
                "life" to "Systems & Values"
            )
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            filters.forEach { (id, label) ->
                CairnSelectChip(
                    label = label,
                    selected = pillarFilter == id,
                    onClick = { pillarFilter = id }
                )
            }
        }

        // Selector Chips across visible domains
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            visibleDomains.forEach { item ->
                val isSelected = item.domain.id == dom.id
                CairnSelectChip(
                    label = "${item.domain.order}. ${item.domain.shortTitle} (${item.evidenceIndexPct}%)",
                    selected = isSelected,
                    onClick = {
                        viewModel.selectWholeLifeDomain(item.domain.id)
                        selectedChoice = 0
                        quizFeedback = null
                    },
                    isEmberHighlight = isSelected
                )
            }
        }

        // Active Domain Detail Surface
        CairnSunkenBox(borderColor = style.ember.copy(alpha = 0.35f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = "DOMAIN #${dom.order.toString().padStart(2, '0')} · ${dom.pillarGroup.uppercase()} · ${activeReadiness.assessmentStateLabel.uppercase()}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                        color = style.emberText
                    )
                    Text(
                        text = dom.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        text = dom.summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = style.text2
                    )
                }
                CairnTagBadge(
                    text = "${activeReadiness.evidenceIndexPct}% Evidence",
                    isEmber = activeReadiness.evidenceBacked
                )
            }

            // Explicit Evidence & Baseline Breakdown
            Surface(
                shape = RoundedCornerShape(style.controlCorner),
                color = style.surface,
                border = BorderStroke(1.dp, style.lineStrong),
                tonalElevation = 0.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "EVIDENCE & BASELINE BREAKDOWN",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                        color = style.emberText
                    )
                    Text(
                        text = "State: ${activeReadiness.assessmentStateLabel} · Quality: ${activeReadiness.evidenceQualityLabel} · Recency: ${activeReadiness.evidenceRecencyLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = style.text
                    )
                    Text(
                        text = "Contributed: ${activeReadiness.contributedSummary}",
                        style = MaterialTheme.typography.labelSmall,
                        color = style.text2
                    )
                    Text(
                        text = "Self-reported baseline: ${activeReadiness.selfReportedSummary}",
                        style = MaterialTheme.typography.labelSmall,
                        color = style.text2
                    )
                    Text(
                        text = "Completed outcomes: ${activeReadiness.completedSummary}",
                        style = MaterialTheme.typography.labelSmall,
                        color = style.text2
                    )
                    Text(
                        text = "Planning excluded (0%): ${activeReadiness.planningExcludedSummary}",
                        style = MaterialTheme.typography.labelSmall,
                        color = style.text2
                    )
                    Text(
                        text = "Unknown: ${activeReadiness.unknownSummary}",
                        style = MaterialTheme.typography.labelSmall,
                        color = style.text2
                    )
                    if (activeReadiness.missingEvidenceItems.isNotEmpty()) {
                        Text(
                            text = "Missing evidence: ${activeReadiness.missingEvidenceItems.joinToString(", ")}",
                            style = MaterialTheme.typography.labelSmall,
                            color = style.text2
                        )
                    }
                    Text(
                        text = "Next useful action: ${activeReadiness.nextStepHint}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = style.emberText
                    )
                }
            }

            // Safety / non-clinical educational boundary note
            Surface(
                shape = RoundedCornerShape(style.controlCorner),
                color = style.surface,
                border = BorderStroke(1.dp, style.line),
                tonalElevation = 0.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = dom.nonClinicalBoundaryNote,
                    style = MaterialTheme.typography.labelSmall,
                    color = style.text2,
                    modifier = Modifier.padding(10.dp)
                )
            }

            // Observable Competencies
            Text(
                text = "OBSERVABLE COMPETENCIES",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                color = style.text2
            )
            dom.competencies.forEach { comp ->
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(comp.title, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = style.text)
                    Text(comp.observableIndicator, style = MaterialTheme.typography.labelSmall, color = style.text2)
                }
            }

            // Lessons
            Text(
                text = "LESSONS (${activeReadiness.completedLessons}/${activeReadiness.totalLessons})",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                color = style.text2
            )
            dom.lessons.forEach { lesson ->
                val done = lesson.id in progress.completedLessonIds
                Surface(
                    shape = RoundedCornerShape(style.controlCorner),
                    color = style.surface,
                    border = BorderStroke(1.dp, if (done) style.ok.copy(alpha = 0.4f) else style.line),
                    tonalElevation = 0.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = lesson.title,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = style.text,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "${lesson.durationMinutes}m",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                                color = style.emberText
                            )
                        }
                        Text(
                            text = "${lesson.summary} (${PersonalDevelopmentCurriculumCatalog.researchTagLabel(lesson.epistemicTag)})",
                            style = MaterialTheme.typography.bodySmall,
                            color = style.text2
                        )
                        lesson.keyPrinciples.forEach { principle ->
                            Text("• $principle", style = MaterialTheme.typography.labelSmall, color = style.text)
                        }
                        Text(
                            text = "Common trap: ${lesson.commonTrap}",
                            style = MaterialTheme.typography.labelSmall,
                            color = style.text3
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            CairnPrimaryButton(
                                onClick = { viewModel.toggleWholeLifeLesson(lesson.id) },
                                containerColor = if (done) style.ok else style.ember,
                                contentColor = style.onEmber,
                                modifier = Modifier.heightIn(min = 48.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Text(if (done) "Completed ✓" else "Mark Done", style = MaterialTheme.typography.labelSmall)
                            }
                            CairnSecondaryButton(
                                onClick = { viewModel.saveWholeLifeLessonToRecall(lesson.id) },
                                modifier = Modifier.heightIn(min = 48.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Text("Save to Recall", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }

            // Practical Decision Check Quiz
            Text(
                text = "SCENARIO CHECK ${if (activeReadiness.exercisePassed) "· PASSED ✓" else ""}",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                color = style.text2
            )
            Text(dom.exercise.prompt, style = MaterialTheme.typography.bodySmall, color = style.text)
            dom.exercise.options.forEachIndexed { idx, opt ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .selectable(
                            selected = selectedChoice == idx,
                            role = Role.RadioButton,
                            onClick = { selectedChoice = idx }
                        )
                ) {
                    RadioButton(
                        selected = selectedChoice == idx,
                        onClick = null
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = opt,
                        style = MaterialTheme.typography.labelSmall,
                        color = style.text,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            quizFeedback?.let { fb ->
                Text(
                    text = if (fb.isCorrect) "Well judged: ${fb.explanation}" else "Revisit principle: ${fb.explanation}",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (fb.isCorrect) style.ok else style.danger
                )
            }

            // Connected Action Row
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CairnPrimaryButton(
                    onClick = {
                        quizFeedback = viewModel.submitWholeLifeExercise(dom.id, selectedChoice)
                    },
                    modifier = Modifier.heightIn(min = 48.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text("Check Answer", style = MaterialTheme.typography.labelSmall)
                }
                CairnSecondaryButton(
                    onClick = { viewModel.logWholeLifePracticalAction(dom.id) },
                    modifier = Modifier.heightIn(min = 48.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text("Log Rep (${activeReadiness.actionsLogged})", style = MaterialTheme.typography.labelSmall)
                }
                CairnSecondaryButton(
                    onClick = {
                        viewModel.scheduleWholeLifeDomainBlock(dom.id)
                        onNavigate(SanctuaryRoute.TIME_BLOCK)
                    },
                    modifier = Modifier.heightIn(min = 48.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text("Schedule ${dom.defaultBlockMinutes}m", style = MaterialTheme.typography.labelSmall)
                }
                val routeAction = dom.linkedRouteAction
                if (routeAction != null) {
                    CairnSecondaryButton(
                        onClick = {
                            when (routeAction) {
                                "money" -> viewModel.openMoneyPillar("overview")
                                "english_studio" -> viewModel.openEnglishStudio()
                                "personal_dev" -> viewModel.openLearningEcosystem()
                                "toolkit" -> viewModel.openLifeToolkit(ToolkitTab.DUMP)
                                "urge" -> onNavigate(SanctuaryRoute.URGE)
                                "settings" -> onNavigate(SanctuaryRoute.SETTINGS)
                            }
                        },
                        modifier = Modifier.heightIn(min = 48.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(dom.specialActionLabel ?: "Open Hub ↗", style = MaterialTheme.typography.labelSmall)
                    }
                } else {
                    val targetHub = GrowthHub.entries.firstOrNull { it.id == dom.linkedGrowthHubId }
                    if (targetHub != null && targetHub != GrowthHub.DOMAINS) {
                        CairnSecondaryButton(
                            onClick = { viewModel.selectGrowthHub(targetHub) },
                            modifier = Modifier.heightIn(min = 48.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text("Open ${targetHub.label} ↗", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
    }
}
