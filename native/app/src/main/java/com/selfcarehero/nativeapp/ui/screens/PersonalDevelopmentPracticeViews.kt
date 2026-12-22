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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.selfcarehero.nativeapp.domain.LearningEcosystemState
import com.selfcarehero.nativeapp.domain.LearningEcosystemSummarySnapshot
import com.selfcarehero.nativeapp.domain.LearningExerciseSpec
import com.selfcarehero.nativeapp.domain.LearningLessonSpec
import com.selfcarehero.nativeapp.domain.LearningStructuredFeedback
import com.selfcarehero.nativeapp.domain.PersonalDevelopmentCurriculumCatalog
import com.selfcarehero.nativeapp.domain.PersonalDevelopmentEcosystemEngine
import com.selfcarehero.nativeapp.ui.SanctuaryViewModel
import com.selfcarehero.nativeapp.ui.advancePersonalDevScenario
import com.selfcarehero.nativeapp.ui.completePersonalDevLesson
import com.selfcarehero.nativeapp.ui.components.CairnCard
import com.selfcarehero.nativeapp.ui.components.CairnIcons
import com.selfcarehero.nativeapp.ui.components.CairnPrimaryButton
import com.selfcarehero.nativeapp.ui.components.CairnProgressTrack
import com.selfcarehero.nativeapp.ui.components.CairnSecondaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSectionTitle
import com.selfcarehero.nativeapp.ui.components.CairnSelectChip
import com.selfcarehero.nativeapp.ui.components.CairnStatPill
import com.selfcarehero.nativeapp.ui.components.CairnSunkenBox
import com.selfcarehero.nativeapp.ui.components.CairnTagBadge
import com.selfcarehero.nativeapp.ui.logPersonalDevAppliedChallenge
import com.selfcarehero.nativeapp.ui.openPersonalDevLesson
import com.selfcarehero.nativeapp.ui.openPersonalDevScenario
import com.selfcarehero.nativeapp.ui.resetPersonalDevScenario
import com.selfcarehero.nativeapp.ui.retryPersonalDevExercise
import com.selfcarehero.nativeapp.ui.reviewPersonalDevItem
import com.selfcarehero.nativeapp.ui.schedulePersonalDevTimeBlock
import com.selfcarehero.nativeapp.ui.selectPersonalDevDomain
import com.selfcarehero.nativeapp.ui.setPersonalDevDailyReviewCap
import com.selfcarehero.nativeapp.ui.submitPersonalDevExercise
import com.selfcarehero.nativeapp.ui.theme.LocalSanctuaryStyle

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun EcosystemPathTab(
    eco: LearningEcosystemState,
    summary: LearningEcosystemSummarySnapshot,
    viewModel: SanctuaryViewModel
) {
    val style = LocalSanctuaryStyle.current
    val domain = PersonalDevelopmentCurriculumCatalog.domainById(eco.activeDomainId)
        ?: PersonalDevelopmentCurriculumCatalog.DOMAINS.first()
    val pathway = PersonalDevelopmentCurriculumCatalog.pathwayForDomain(domain.id)
        ?: PersonalDevelopmentCurriculumCatalog.PATHWAYS.first()
    val palette = style.categoryPalette(domain.categoryKey)

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item(key = "path-domain-switcher") {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(PersonalDevelopmentCurriculumCatalog.DOMAINS, key = { it.id }) { d ->
                    CairnSelectChip(
                        label = "${d.code}. ${d.shortTitle}",
                        selected = d.id == domain.id,
                        onClick = { viewModel.selectPersonalDevDomain(d.id, openPath = true) }
                    )
                }
            }
        }

        item(key = "path-header") {
            CairnCard(borderColor = palette.border) {
                CairnSectionTitle(
                    title = pathway.title,
                    subtitle = pathway.targetOutcome,
                    categoryKey = domain.categoryKey,
                    icon = CairnIcons.Compass
                )
                Text(
                    text = pathway.summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = style.text2
                )
                if (!domain.nonClinicalDisclaimer.isNullOrBlank()) {
                    CairnSunkenBox {
                        Text(
                            text = domain.nonClinicalDisclaimer,
                            style = MaterialTheme.typography.labelSmall,
                            color = style.text2
                        )
                    }
                }
                val snap = summary.domainSnapshots.firstOrNull { it.domain.id == domain.id }
                if (snap != null) {
                    CairnProgressTrack(
                        progress = snap.progressPercent / 100f,
                        categoryKey = domain.categoryKey,
                        indicatorColor = palette.ink
                    )
                }
                CairnSunkenBox {
                    Text(
                        text = "Evidence guide: Quiz checks, keyword rubrics, self-reports, and reflections do NOT prove real-world mastery. Deeper advanced/research-literacy units beyond the authored stages below are not yet included.",
                        style = MaterialTheme.typography.labelSmall,
                        color = style.text2
                    )
                }
            }
        }

        items(pathway.stages, key = { it.id }) { stage ->
            val stageModules = stage.moduleIds.mapNotNull { PersonalDevelopmentCurriculumCatalog.moduleById(it) }
            CairnCard {
                CairnTagBadge(text = "Stage ${stage.index} · ${stage.levelLabel}")
                Text(
                    text = stage.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text,
                    modifier = Modifier.semantics { heading() }
                )
                Text(text = stage.subtitle, style = MaterialTheme.typography.bodySmall, color = style.text2)

                stageModules.forEach { mod ->
                    val modLessons = PersonalDevelopmentCurriculumCatalog.lessonsForModule(mod.id)
                    modLessons.forEach { lesson ->
                        val prog = eco.lessonProgressById[lesson.id]
                        val prereqsMet = PersonalDevelopmentEcosystemEngine.arePrerequisitesMet(eco, lesson.id)
                        val unmetPrereqs = lesson.prerequisiteLessonIds.filter { pid ->
                            eco.lessonProgressById[pid]?.completed != true
                        }.mapNotNull { PersonalDevelopmentCurriculumCatalog.lessonById(it)?.title }
                        val statusLabel = when {
                            prog?.completed == true -> "Completed"
                            prog?.explored == true -> "In progress"
                            lesson.isOptional -> "Optional"
                            prereqsMet -> "Ready"
                            else -> "Preview OK"
                        }
                        Surface(
                            shape = RoundedCornerShape(style.controlCorner),
                            color = style.surface,
                            border = BorderStroke(1.dp, if (prog?.completed == true) palette.ink else style.line),
                            tonalElevation = 0.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clickable(role = Role.Button) {
                                    viewModel.openPersonalDevLesson(lesson.id)
                                }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                    Text(
                                        text = "${lesson.orderIndex}. ${lesson.title}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        color = style.text
                                    )
                                    Text(
                                        text = (if (lesson.isOptional) "Optional · " else "Core · ") +
                                            "${lesson.estimatedMinutes} min · ${PersonalDevelopmentCurriculumCatalog.researchTagLabel(lesson.researchTag)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = style.text2,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (unmetPrereqs.isNotEmpty() && prog?.completed != true) {
                                        Text(
                                            text = "Suggested first: ${unmetPrereqs.joinToString(", ")}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = style.text2,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                CairnTagBadge(text = statusLabel)
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun EcosystemLessonTab(
    eco: LearningEcosystemState,
    lesson: LearningLessonSpec,
    lowEnergy: Boolean,
    viewModel: SanctuaryViewModel,
    onOpenEnglishScenario: (String) -> Unit
) {
    val style = LocalSanctuaryStyle.current
    val domain = PersonalDevelopmentCurriculumCatalog.domainById(lesson.domainId)
        ?: PersonalDevelopmentCurriculumCatalog.DOMAINS.first()
    val palette = style.categoryPalette(domain.categoryKey)
    val prog = eco.lessonProgressById[lesson.id]

    var appliedContext by remember(lesson.id) { mutableStateOf("") }
    var appliedNote by remember(lesson.id) { mutableStateOf("") }
    var appliedConfidence by remember(lesson.id) { mutableIntStateOf(3) }
    var showAppliedConfirm by remember(lesson.id) { mutableStateOf<String?>(null) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item(key = "lesson-header-${lesson.id}") {
            CairnCard(borderColor = palette.border) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CairnTagBadge(text = "${domain.code}. ${domain.shortTitle}")
                    CairnTagBadge(
                        text = PersonalDevelopmentCurriculumCatalog.researchTagLabel(lesson.researchTag)
                    )
                    if (lesson.isOptional) {
                        CairnTagBadge(text = "Optional enrichment")
                    }
                    if (prog?.completed == true) {
                        CairnTagBadge(text = "Completed", isEmber = true)
                    }
                }
                if (prog != null && (prog.assessmentHistory.isNotEmpty() || prog.archivedCompletionHistory.isNotEmpty())) {
                    val vNote = if (prog.archivedCompletionHistory.isNotEmpty()) {
                        " · Prior version(s) preserved: ${prog.archivedCompletionHistory.size}"
                    } else ""
                    Text(
                        text = "History kept: ${prog.assessmentHistory.size} recorded attempt(s)$vNote",
                        style = MaterialTheme.typography.labelSmall,
                        color = style.text2
                    )
                }
                Text(
                    text = lesson.title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text,
                    modifier = Modifier.semantics { heading() }
                )
                Text(
                    text = lesson.summary,
                    style = MaterialTheme.typography.bodyMedium,
                    color = style.text2
                )
                CairnSunkenBox {
                    Text(
                        text = "Why it matters: ${lesson.whyItMatters}",
                        style = MaterialTheme.typography.bodySmall,
                        color = style.text
                    )
                    Text(
                        text = "Epistemic note: ${lesson.researchNote}",
                        style = MaterialTheme.typography.labelSmall,
                        color = style.text2
                    )
                }
                if (!domain.nonClinicalDisclaimer.isNullOrBlank()) {
                    Text(
                        text = domain.nonClinicalDisclaimer,
                        style = MaterialTheme.typography.labelSmall,
                        color = style.text2
                    )
                }
            }
        }

        item(key = "lesson-content-${lesson.id}") {
            CairnCard {
                Text(
                    text = "Learning objectives",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text
                )
                lesson.learningObjectives.forEach { obj ->
                    Text(text = "• $obj", style = MaterialTheme.typography.bodySmall, color = style.text2)
                }
                Text(
                    text = "Core explanation",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text,
                    modifier = Modifier.padding(top = 6.dp)
                )
                Text(text = lesson.coreExplanation, style = MaterialTheme.typography.bodyMedium, color = style.text)
                if (lesson.concreteExamples.isNotEmpty()) {
                    Text(
                        text = "Concrete examples",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                    lesson.concreteExamples.forEach { ex ->
                        Text(text = "– $ex", style = MaterialTheme.typography.bodySmall, color = style.text2)
                    }
                }
                if (lesson.commonMisconceptions.isNotEmpty()) {
                    Text(
                        text = "Common misconception",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                    lesson.commonMisconceptions.forEach { mis ->
                        Text(text = mis, style = MaterialTheme.typography.bodySmall, color = style.text2)
                    }
                }
                if (lesson.englishStudioScenarioId != null) {
                    CairnSecondaryButton(onClick = { onOpenEnglishScenario(lesson.englishStudioScenarioId) }) {
                        Text(text = "Practise in English Studio")
                    }
                }
            }
        }

        items(lesson.exercises, key = { it.id }) { exercise ->
            EcosystemExerciseCard(
                lessonId = lesson.id,
                exercise = exercise,
                submitted = prog?.exerciseSubmitted?.get(exercise.id) == true,
                wasCorrect = prog?.exerciseCorrect?.get(exercise.id) == true,
                savedNote = if (exercise.isNonGradedReflection) prog?.privateReflectionNote.orEmpty() else "",
                viewModel = viewModel
            )
        }

        item(key = "lesson-apply-${lesson.id}") {
            CairnCard {
                Text(
                    text = "Real-world application",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text,
                    modifier = Modifier.semantics { heading() }
                )
                Text(text = lesson.appliedChallengePrompt, style = MaterialTheme.typography.bodySmall, color = style.text2)
                OutlinedTextField(
                    value = appliedContext,
                    onValueChange = { appliedContext = it },
                    label = { Text("Context (e.g., team meeting, family dinner)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = appliedNote,
                    onValueChange = { appliedNote = it },
                    label = { Text("What happened when you tried it?") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    (1..5).forEach { rating ->
                        CairnSelectChip(
                            label = "$rating/5",
                            selected = appliedConfidence == rating,
                            onClick = { appliedConfidence = rating }
                        )
                    }
                }
                CairnSecondaryButton(
                    onClick = {
                        val saved = viewModel.logPersonalDevAppliedChallenge(
                            lessonId = lesson.id,
                            domainId = lesson.domainId,
                            contextLabel = appliedContext,
                            outcomeNote = appliedNote,
                            confidenceRating = appliedConfidence
                        )
                        if (saved) {
                            appliedContext = ""
                            appliedNote = ""
                            showAppliedConfirm = "Logged — moves competency evidence honestly toward Applied."
                        }
                    }
                ) {
                    Text(text = "Log Real-World Attempt")
                }
                showAppliedConfirm?.let { msg ->
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.ink,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                    )
                }
            }
        }

        item(key = "lesson-complete-${lesson.id}") {
            CairnCard {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CairnPrimaryButton(
                        onClick = {
                            viewModel.completePersonalDevLesson(
                                lessonId = lesson.id,
                                lowEnergyAdapted = lowEnergy,
                                saveToRecallCard = true
                            )
                        }
                    ) {
                        Text(
                            text = when {
                                prog?.completed == true -> "Save & Refresh Recall Card"
                                lowEnergy -> "Complete (2-min Minimum)"
                                else -> "Complete Lesson"
                            }
                        )
                    }
                    CairnSecondaryButton(
                        onClick = { viewModel.schedulePersonalDevTimeBlock(lesson.id, lesson.estimatedMinutes) }
                    ) {
                        Text(text = "Schedule Block")
                    }
                }
            }
        }
    }
}

@Composable
private fun EcosystemExerciseCard(
    lessonId: String,
    exercise: LearningExerciseSpec,
    submitted: Boolean,
    wasCorrect: Boolean,
    savedNote: String,
    viewModel: SanctuaryViewModel
) {
    val style = LocalSanctuaryStyle.current
    var textInput by remember(exercise.id) { mutableStateOf(savedNote) }
    var feedbackHeadline by remember(exercise.id) { mutableStateOf<String?>(null) }
    var feedbackDetail by remember(exercise.id) { mutableStateOf<String?>(null) }
    var structuredFeedback by remember(exercise.id) { mutableStateOf<LearningStructuredFeedback?>(null) }

    CairnCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            CairnTagBadge(
                text = when (exercise.kind) {
                    "open_reflection" -> "Private Reflection"
                    "fallacy_spot" -> "Reasoning Check"
                    "argument_evaluation" -> "Argument Audit"
                    "multi_step" -> "Multi-Step Plan"
                    "evidence_check" -> "Evidence Check"
                    "rewrite_prompt" -> "Active Rewrite"
                    "scenario_analysis" -> "Scenario Check"
                    else -> "Quick Check"
                }
            )
            if (submitted && !exercise.isNonGradedReflection) {
                CairnTagBadge(
                    text = if (wasCorrect) "Passed" else "Review queued",
                    isEmber = !wasCorrect
                )
            }
        }
        Text(
            text = exercise.prompt,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = style.text
        )
        if (exercise.argumentPremises.isNotEmpty()) {
            CairnSunkenBox {
                exercise.argumentPremises.forEach { premise ->
                    Text(text = premise, style = MaterialTheme.typography.labelSmall, color = style.text)
                }
            }
        }
        if (exercise.multiStepPrompts.isNotEmpty()) {
            CairnSunkenBox {
                exercise.multiStepPrompts.forEach { step ->
                    Text(text = step, style = MaterialTheme.typography.labelSmall, color = style.text2)
                }
            }
        }
        if (exercise.contextHint.isNotBlank()) {
            Text(text = exercise.contextHint, style = MaterialTheme.typography.labelSmall, color = style.text2)
        }

        if (exercise.options.isNotEmpty()) {
            exercise.options.forEachIndexed { idx, opt ->
                Surface(
                    shape = RoundedCornerShape(style.controlCorner),
                    color = style.surface,
                    border = BorderStroke(1.dp, style.line),
                    tonalElevation = 0.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clickable(role = Role.Button) {
                            val outcome = viewModel.submitPersonalDevExercise(
                                lessonId = lessonId,
                                exerciseId = exercise.id,
                                submittedInput = idx.toString()
                            )
                            feedbackHeadline = outcome.headline
                            feedbackDetail = outcome.detail
                            structuredFeedback = outcome.structuredFeedback
                        }
                ) {
                    Text(
                        text = opt,
                        style = MaterialTheme.typography.bodySmall,
                        color = style.text,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        } else {
            OutlinedTextField(
                value = textInput,
                onValueChange = { textInput = it },
                label = {
                    Text(
                        when {
                            exercise.isNonGradedReflection -> "Private note (local vault only)"
                            exercise.kind == "multi_step" -> "Write 1 short line per step"
                            else -> "Write your revised response"
                        }
                    )
                },
                minLines = if (exercise.kind == "multi_step") 3 else 2,
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CairnPrimaryButton(
                    onClick = {
                        val outcome = viewModel.submitPersonalDevExercise(
                            lessonId = lessonId,
                            exerciseId = exercise.id,
                            submittedInput = textInput
                        )
                        feedbackHeadline = outcome.headline
                        feedbackDetail = outcome.detail
                        structuredFeedback = outcome.structuredFeedback
                    }
                ) {
                    Text(text = if (exercise.isNonGradedReflection) "Save Privately" else "Check Response")
                }
                if (submitted) {
                    CairnSecondaryButton(
                        onClick = {
                            viewModel.retryPersonalDevExercise(lessonId, exercise.id)
                            feedbackHeadline = null
                            feedbackDetail = null
                            structuredFeedback = null
                        }
                    ) {
                        Text(text = "Retry")
                    }
                }
            }
        }

        if (feedbackHeadline != null) {
            CairnSunkenBox(
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
            ) {
                Text(
                    text = feedbackHeadline.orEmpty(),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text
                )
                Text(
                    text = feedbackDetail.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = style.text2
                )
                structuredFeedback?.let { sf ->
                    if (sf.understoodCorrectly.isNotBlank()) {
                        Text(
                            text = "Understood: ${sf.understoodCorrectly}",
                            style = MaterialTheme.typography.labelSmall,
                            color = style.text
                        )
                    }
                    if (sf.whatWasMissing.isNotBlank()) {
                        Text(
                            text = "Gap check: ${sf.whatWasMissing}",
                            style = MaterialTheme.typography.labelSmall,
                            color = style.text2
                        )
                    }
                    if (sf.alternativeExplanation.isNotBlank()) {
                        Text(
                            text = "Alternative view: ${sf.alternativeExplanation}",
                            style = MaterialTheme.typography.labelSmall,
                            color = style.text2
                        )
                    }
                    if (sf.howToImprove.isNotBlank()) {
                        Text(
                            text = "Next tweak: ${sf.howToImprove}",
                            style = MaterialTheme.typography.labelSmall,
                            color = style.text2
                        )
                    }
                    Text(
                        text = sf.evaluationMethod,
                        style = MaterialTheme.typography.labelSmall,
                        color = style.text2
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun EcosystemScenariosTab(
    eco: LearningEcosystemState,
    viewModel: SanctuaryViewModel
) {
    val style = LocalSanctuaryStyle.current
    val activeScenario = remember(eco.activeScenarioId) {
        PersonalDevelopmentCurriculumCatalog.scenarioById(eco.activeScenarioId)
            ?: PersonalDevelopmentCurriculumCatalog.SCENARIOS.first()
    }
    val progress = eco.scenarioProgressById[activeScenario.id]
    val activeTurn = remember(activeScenario.id, progress?.currentTurnId) {
        activeScenario.turns.firstOrNull { it.id == progress?.currentTurnId }
            ?: activeScenario.turns.first()
    }
    var lastOutcomeHeadline by remember(activeScenario.id) { mutableStateOf<String?>(null) }
    var lastOutcomeDetail by remember(activeScenario.id) { mutableStateOf<String?>(null) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item(key = "scenario-selector") {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(PersonalDevelopmentCurriculumCatalog.SCENARIOS, key = { it.id }) { sc ->
                    CairnSelectChip(
                        label = sc.title.take(22),
                        selected = sc.id == activeScenario.id,
                        onClick = { viewModel.openPersonalDevScenario(sc.id) }
                    )
                }
            }
        }

        item(key = "active-scenario-${activeScenario.id}") {
            val domain = PersonalDevelopmentCurriculumCatalog.domainById(activeScenario.domainId)
            CairnCard {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CairnTagBadge(text = domain?.shortTitle ?: "Scenario")
                    if (progress?.completed == true) {
                        CairnTagBadge(text = "Completed", isEmber = true)
                    }
                }
                Text(
                    text = activeScenario.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text,
                    modifier = Modifier.semantics { heading() }
                )
                Text(text = activeScenario.subtitle, style = MaterialTheme.typography.bodySmall, color = style.text2)
                if (activeScenario.learningObjective.isNotBlank()) {
                    CairnSunkenBox {
                        Text(
                            text = "Objective: ${activeScenario.learningObjective}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = style.text
                        )
                        if (activeScenario.relevantInformation.isNotBlank()) {
                            Text(
                                text = "Context: ${activeScenario.relevantInformation}",
                                style = MaterialTheme.typography.labelSmall,
                                color = style.text2
                            )
                        }
                        if (activeScenario.evaluationCriteria.isNotEmpty()) {
                            Text(
                                text = "What matters: ${activeScenario.evaluationCriteria.joinToString(" · ")}",
                                style = MaterialTheme.typography.labelSmall,
                                color = style.text2
                            )
                        }
                    }
                }
                if (progress?.completed == true && activeScenario.transferableLesson.isNotBlank()) {
                    CairnSunkenBox {
                        Text(
                            text = "Transferable lesson: ${activeScenario.transferableLesson}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = style.text
                        )
                    }
                }
                if (activeScenario.ethicalFraming.isNotBlank()) {
                    Text(text = activeScenario.ethicalFraming, style = MaterialTheme.typography.labelSmall, color = style.text2)
                }
            }
        }

        item(key = "turn-${activeScenario.id}-${activeTurn.id}") {
            CairnCard {
                Text(
                    text = activeTurn.prompt,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = style.text
                )
                if (activeTurn.contextNote.isNotBlank()) {
                    Text(text = activeTurn.contextNote, style = MaterialTheme.typography.labelSmall, color = style.text2)
                }
                activeTurn.options.forEach { opt ->
                    Surface(
                        shape = RoundedCornerShape(style.controlCorner),
                        color = style.surface,
                        border = BorderStroke(1.dp, style.line),
                        tonalElevation = 0.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clickable(role = Role.Button) {
                                val res = viewModel.advancePersonalDevScenario(activeScenario.id, opt.id)
                                lastOutcomeHeadline = res.headline
                                lastOutcomeDetail = "${opt.responseMove}\n${res.detail}"
                            }
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = opt.label,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = style.text
                            )
                            Text(
                                text = opt.responseMove,
                                style = MaterialTheme.typography.labelSmall,
                                color = style.text2
                            )
                        }
                    }
                }
                if (lastOutcomeHeadline != null) {
                    CairnSunkenBox(modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }) {
                        Text(
                            text = lastOutcomeHeadline.orEmpty(),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = style.text
                        )
                        Text(text = lastOutcomeDetail.orEmpty(), style = MaterialTheme.typography.bodySmall, color = style.text2)
                    }
                }
                CairnSecondaryButton(
                    onClick = {
                        viewModel.resetPersonalDevScenario(activeScenario.id)
                        lastOutcomeHeadline = null
                        lastOutcomeDetail = null
                    }
                ) {
                    Text(text = "Restart Scenario")
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun EcosystemReviewAndEvidenceTab(
    eco: LearningEcosystemState,
    summary: LearningEcosystemSummarySnapshot,
    todayStr: String,
    lowEnergy: Boolean,
    viewModel: SanctuaryViewModel
) {
    val style = LocalSanctuaryStyle.current
    val dueItems = remember(eco.reviewQueue, eco.dailyReviewCap, lowEnergy, todayStr) {
        val allDue = eco.reviewQueue.filter { !it.resolved && it.dueDateStr <= todayStr }
        if (lowEnergy) emptyList() else allDue.take(eco.dailyReviewCap)
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item(key = "review-cap-card") {
            CairnCard {
                CairnSectionTitle(
                    title = "Calm Recall Queue",
                    subtitle = "Capped daily retrieval—no overdue guilt walls",
                    categoryKey = "learning",
                    icon = CairnIcons.BookOpen
                )
                Text(
                    text = if (lowEnergy) {
                        "Low-Energy Mode paused recall cards for today."
                    } else {
                        "Showing ${dueItems.size} of ${summary.dueReviewCountTotal} due cards (daily cap: ${eco.dailyReviewCap})."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = style.text2
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(2, 4, 6, 10).forEach { cap ->
                        CairnSelectChip(
                            label = "$cap/day",
                            selected = eco.dailyReviewCap == cap,
                            onClick = { viewModel.setPersonalDevDailyReviewCap(cap) }
                        )
                    }
                }
            }
        }

        if (dueItems.isNotEmpty()) {
            items(dueItems, key = { it.id }) { item ->
                var showAnswer by remember(item.id) { mutableStateOf(false) }
                CairnCard {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text
                    )
                    Text(text = item.prompt, style = MaterialTheme.typography.bodyMedium, color = style.text)
                    if (showAnswer) {
                        CairnSunkenBox {
                            Text(text = item.answer, style = MaterialTheme.typography.bodySmall, color = style.text2)
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(1 to "Blanked", 2 to "Fuzzy", 4 to "Got It", 5 to "Effortless").forEach { (grade, label) ->
                                CairnSelectChip(
                                    label = label,
                                    selected = false,
                                    onClick = {
                                        viewModel.reviewPersonalDevItem(item.id, grade)
                                        showAnswer = false
                                    }
                                )
                            }
                        }
                    } else {
                        CairnSecondaryButton(onClick = { showAnswer = true }) {
                            Text(text = "Reveal Answer")
                        }
                    }
                }
            }
        }

        item(key = "competency-evidence-header") {
            Text(
                text = "Honest Competency Evidence",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = style.text,
                modifier = Modifier.semantics { heading() }
            )
        }

        items(summary.domainSnapshots, key = { "ev_${it.domain.id}" }) { snap ->
            CairnCard {
                Text(
                    text = "${snap.domain.code}. ${snap.domain.title}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text
                )
                snap.competencies.forEach { comp ->
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(
                                    text = comp.competency.title,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium,
                                    color = style.text,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = comp.evidenceSummary,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = style.text2,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            CairnStatPill(label = "Evidence", value = comp.evidenceStage, categoryKey = snap.domain.categoryKey)
                        }
                        val facets = buildList {
                            if (comp.contentCompleted) add("Read")
                            if (comp.skillPracticed) add("Practised")
                            if (comp.skillDemonstratedInExercises) add("Demonstrated")
                            if (comp.skillRepeatedlyDemonstrated) add("Repeated")
                            if (comp.realWorldApplicationObserved) add("Real-world")
                        }
                        Text(
                            text = if (facets.isEmpty()) comp.confidenceNote else "${facets.joinToString(" · ")} — ${comp.confidenceNote}",
                            style = MaterialTheme.typography.labelSmall,
                            color = style.text2,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
