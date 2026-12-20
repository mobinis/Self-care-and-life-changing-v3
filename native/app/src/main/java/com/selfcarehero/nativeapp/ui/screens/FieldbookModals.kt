package com.selfcarehero.nativeapp.ui.screens

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.DateTimeUtils
import com.selfcarehero.nativeapp.domain.FieldbookChecklistGroup
import com.selfcarehero.nativeapp.domain.FieldbookCollection
import com.selfcarehero.nativeapp.domain.FieldbookCreationDraft
import com.selfcarehero.nativeapp.domain.FieldbookDecisionBlock
import com.selfcarehero.nativeapp.domain.FieldbookDecisionBranch
import com.selfcarehero.nativeapp.domain.FieldbookDeleteImpact
import com.selfcarehero.nativeapp.domain.FieldbookEngine
import com.selfcarehero.nativeapp.domain.FieldbookGuide
import com.selfcarehero.nativeapp.domain.FieldbookIngredient
import com.selfcarehero.nativeapp.domain.FieldbookProjectBlock
import com.selfcarehero.nativeapp.domain.FieldbookProjectPhase
import com.selfcarehero.nativeapp.domain.FieldbookPurposeIds
import com.selfcarehero.nativeapp.domain.FieldbookPurposeMeta
import com.selfcarehero.nativeapp.domain.FieldbookRecipeBlock
import com.selfcarehero.nativeapp.domain.FieldbookReferenceBlock
import com.selfcarehero.nativeapp.domain.FieldbookRememberBlock
import com.selfcarehero.nativeapp.domain.FieldbookReminderConfig
import com.selfcarehero.nativeapp.domain.FieldbookShapeIds
import com.selfcarehero.nativeapp.domain.FieldbookSituationBlock
import com.selfcarehero.nativeapp.domain.FieldbookSkillPathBlock
import com.selfcarehero.nativeapp.domain.FieldbookStep
import com.selfcarehero.nativeapp.domain.FieldbookTroubleshootBlock
import com.selfcarehero.nativeapp.domain.FieldbookTroubleshootCause
import com.selfcarehero.nativeapp.domain.FieldbookUseLog
import com.selfcarehero.nativeapp.ui.components.CairnIcons
import com.selfcarehero.nativeapp.ui.components.CairnPrimaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSecondaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSelectChip
import com.selfcarehero.nativeapp.ui.components.CairnSunkenBox
import com.selfcarehero.nativeapp.ui.components.CairnSwitch
import com.selfcarehero.nativeapp.ui.components.FieldbookShapePreviewCard
import com.selfcarehero.nativeapp.ui.theme.CairnMonoFamily
import com.selfcarehero.nativeapp.ui.theme.LocalSanctuaryStyle

@Composable
private fun FieldbookModalShell(
    onDismiss: () -> Unit,
    borderColor: Color? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val style = LocalSanctuaryStyle.current
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .padding(horizontal = 16.dp, vertical = 20.dp),
            shape = RoundedCornerShape(style.cardCorner),
            color = style.surfaceRaised,
            border = BorderStroke(1.dp, borderColor ?: style.lineStrong),
            tonalElevation = 0.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                content = content
            )
        }
    }
}

/**
 * Step-by-step guided Fieldbook creator:
 * Step 0 = Plain-language intent chooser with inline shape previews visible on every card
 * Steps 10..13 = "I'm not sure" 1-question-at-a-time helper (3 questions + recommendation preview)
 * Step 2 = "What should we call this?" (1 clean question + shape swap / custom sections)
 * Step 3 = "When will you want to use this?" (Context categories + optional note + Skip)
 * Step 4 = "Keep this fresh?" (Optional gentle reminder + Save)
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FieldbookGuidedCreationDialog(
    initialDraft: FieldbookCreationDraft?,
    collections: List<FieldbookCollection>,
    onSaveDraft: (FieldbookCreationDraft?) -> Unit,
    onCreateGuide: (FieldbookGuide, openFullEditor: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val style = LocalSanctuaryStyle.current
    // 0 = intent, 10/11/12/13 = not-sure 1-question funnel, 2 = title, 3 = context, 4 = keep fresh
    var stepIndex by rememberSaveable { mutableIntStateOf(0) }
    var selectedIntentKey by rememberSaveable { mutableStateOf(initialDraft?.intentKey?.ifBlank { "order" } ?: "order") }
    var chosenShape by rememberSaveable { mutableStateOf(initialDraft?.shape ?: FieldbookShapeIds.STEP_GUIDE) }
    var chosenPurpose by rememberSaveable { mutableStateOf(initialDraft?.purpose ?: FieldbookPurposeIds.MAKE_DO) }
    var title by rememberSaveable { mutableStateOf(initialDraft?.title ?: "") }
    var whenToUse by rememberSaveable { mutableStateOf(initialDraft?.whenToUse ?: "") }
    var summary by rememberSaveable { mutableStateOf(initialDraft?.summary ?: "") }
    var collectionId by rememberSaveable { mutableStateOf(initialDraft?.collectionId ?: "") }
    var contextTags by rememberSaveable { mutableStateOf(initialDraft?.contextTags.orEmpty()) }
    var customSections by rememberSaveable {
        mutableStateOf(
            initialDraft?.customSections.orEmpty().ifEmpty { listOf("steps", "notes") }
        )
    }
    var reminderMode by rememberSaveable { mutableStateOf(initialDraft?.reminderMode ?: "none") }
    var reminderIntervalDays by rememberSaveable { mutableStateOf("7") }
    var titleError by remember { mutableStateOf<String?>(null) }

    // 1-question-at-a-time "Not sure" funnel answers
    var unsureGoal by rememberSaveable { mutableStateOf("act") }
    var unsureOrder by rememberSaveable { mutableStateOf("strict_order") }
    var unsureDomain by rememberSaveable { mutableStateOf("general") }

    fun persistDraft() {
        if (title.isNotBlank() || summary.isNotBlank() || whenToUse.isNotBlank() || contextTags.isNotEmpty()) {
            onSaveDraft(
                FieldbookCreationDraft(
                    intentKey = selectedIntentKey,
                    shape = chosenShape,
                    purpose = chosenPurpose,
                    title = title,
                    whenToUse = whenToUse,
                    summary = summary,
                    collectionId = collectionId.ifBlank { null },
                    contextTags = contextTags,
                    customSections = customSections,
                    reminderMode = reminderMode,
                    updatedAtMs = System.currentTimeMillis()
                )
            )
        }
    }

    FieldbookModalShell(
        onDismiss = {
            persistDraft()
            onDismiss()
        }
    ) {
        val headerText = when (stepIndex) {
            0 -> "What are you trying to do?"
            10 -> "Question 1 of 3 · Help type"
            11 -> "Question 2 of 3 · Order"
            12 -> "Question 3 of 3 · Place & moment"
            13 -> "Suggested template"
            2 -> "What should we call this?"
            3 -> "When will you want to use this?"
            else -> "Keep this fresh?"
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = headerText,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                color = style.text,
                modifier = Modifier
                    .weight(1f)
                    .semantics { heading() }
            )
            IconButton(
                onClick = {
                    persistDraft()
                    onDismiss()
                },
                modifier = Modifier.size(48.dp)
            ) {
                Icon(CairnIcons.X, contentDescription = "Close guided builder", tint = style.text2)
            }
        }

        when (stepIndex) {
            0 -> {
                Text(
                    text = "Pick what matches real life — no blank page or rigid category required.",
                    style = MaterialTheme.typography.bodySmall,
                    color = style.text2
                )

                FieldbookEngine.INTENT_OPTIONS.forEach { opt ->
                    val isSelected = selectedIntentKey == opt.key
                    Surface(
                        shape = RoundedCornerShape(style.controlCorner),
                        color = if (isSelected) style.emberSoft else style.surfaceSunken,
                        border = BorderStroke(1.dp, if (isSelected) style.ember else style.line),
                        tonalElevation = 0.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(style.controlCorner))
                            .clickable(role = Role.RadioButton) {
                                selectedIntentKey = opt.key
                                chosenShape = opt.targetShape
                                chosenPurpose = opt.targetPurpose
                                stepIndex = 2
                            }
                            .semantics {
                                role = Role.RadioButton
                                selected = isSelected
                            }
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = opt.promptText,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isSelected) style.emberText else style.text
                            )
                            FieldbookShapePreviewCard(
                                shapeId = opt.targetShape,
                                title = opt.previewTitle,
                                snippet = opt.previewSnippet,
                                compact = true
                            )
                        }
                    }
                }

                // Other card + I'm not sure card
                Surface(
                    shape = RoundedCornerShape(style.controlCorner),
                    color = if (selectedIntentKey == "other") style.emberSoft else style.surfaceSunken,
                    border = BorderStroke(1.dp, if (selectedIntentKey == "other") style.ember else style.line),
                    tonalElevation = 0.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(style.controlCorner))
                        .clickable(role = Role.Button) {
                            selectedIntentKey = "other"
                            chosenShape = FieldbookShapeIds.STEP_GUIDE
                            chosenPurpose = FieldbookPurposeIds.MAKE_DO
                            stepIndex = 2
                        }
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Other · Mix your own sections",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = style.text
                        )
                        Text(
                            text = "Combine steps, checklists, notes, or linked guides freely.",
                            style = MaterialTheme.typography.bodySmall,
                            color = style.text2
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(style.controlCorner),
                    color = style.surfaceSunken,
                    border = BorderStroke(1.dp, style.ember.copy(alpha = 0.4f)),
                    tonalElevation = 0.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(style.controlCorner))
                        .clickable(role = Role.Button) {
                            selectedIntentKey = "not_sure"
                            stepIndex = 10
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "I'm not sure yet",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = style.emberText
                            )
                            Text(
                                text = "Answer 3 quick questions and we'll pick a gentle template.",
                                style = MaterialTheme.typography.bodySmall,
                                color = style.text2
                            )
                        }
                        Icon(CairnIcons.ChevronRight, contentDescription = null, tint = style.emberText)
                    }
                }
            }

            10 -> {
                Text(
                    "Is this mainly to do something, remember something, respond to a moment, or solve a problem?",
                    style = MaterialTheme.typography.bodyMedium,
                    color = style.text
                )
                val choices = listOf(
                    "act" to "Do or make something",
                    "understand" to "Remember something important",
                    "respond" to "Handle a social situation or conversation",
                    "practise" to "Practise a skill over time",
                    "solve" to "Fix something that went wrong",
                    "other" to "Not sure / A bit of several"
                )
                choices.forEach { (id, lbl) ->
                    CairnSecondaryButton(
                        onClick = {
                            unsureGoal = id
                            stepIndex = 11
                        },
                        isActive = unsureGoal == id,
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(lbl) }
                }
                CairnSecondaryButton(onClick = { stepIndex = 0 }, modifier = Modifier.fillMaxWidth()) {
                    Text("Back to options")
                }
            }

            11 -> {
                Text(
                    "Does order matter when you use it?",
                    style = MaterialTheme.typography.bodyMedium,
                    color = style.text
                )
                val choices = listOf(
                    "strict_order" to "Yes — follow steps in order",
                    "flexible_list" to "No — any order works (checklist)",
                    "if_then" to "It depends — if / then choices",
                    "single_card" to "It's a single short card",
                    "not_sure" to "I'm not sure yet"
                )
                choices.forEach { (id, lbl) ->
                    CairnSecondaryButton(
                        onClick = {
                            unsureOrder = id
                            stepIndex = 12
                        },
                        isActive = unsureOrder == id,
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(lbl) }
                }
                CairnSecondaryButton(onClick = { stepIndex = 10 }, modifier = Modifier.fillMaxWidth()) {
                    Text("Back")
                }
            }

            12 -> {
                Text(
                    "Where will you use it most?",
                    style = MaterialTheme.typography.bodyMedium,
                    color = style.text
                )
                val choices = listOf(
                    "kitchen" to "Cooking / kitchen",
                    "social" to "Conversations & people",
                    "repair" to "Repairs, tools & safety",
                    "project" to "A larger multi-part project",
                    "general" to "Everyday life, work or study",
                    "other" to "Other / I'm not sure"
                )
                choices.forEach { (id, lbl) ->
                    CairnSecondaryButton(
                        onClick = {
                            unsureDomain = id
                            stepIndex = 13
                        },
                        isActive = unsureDomain == id,
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(lbl) }
                }
                CairnSecondaryButton(onClick = { stepIndex = 11 }, modifier = Modifier.fillMaxWidth()) {
                    Text("Back")
                }
            }

            13 -> {
                val recommendation = remember(unsureGoal, unsureOrder, unsureDomain) {
                    FieldbookEngine.recommendShapeForUnsureAnswers(unsureGoal, unsureOrder, unsureDomain)
                }
                var previewShape by remember(recommendation.id) { mutableStateOf(recommendation.id) }
                val meta = FieldbookEngine.shapeMeta(previewShape)
                FieldbookShapePreviewCard(
                    shapeId = meta.id,
                    title = "Best fit: ${meta.label}",
                    snippet = meta.oneLineHint
                )
                Text("Prefer a different template? Pick one anytime:", style = MaterialTheme.typography.labelMedium, color = style.text2)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    FieldbookEngine.SHAPE_CATALOG.forEach { sm ->
                        CairnSelectChip(
                            label = sm.label,
                            selected = previewShape == sm.id,
                            onClick = { previewShape = sm.id },
                            isEmberHighlight = true
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    CairnSecondaryButton(onClick = { stepIndex = 12 }, modifier = Modifier.weight(1f)) {
                        Text("Back")
                    }
                    CairnPrimaryButton(
                        onClick = {
                            chosenShape = meta.id
                            chosenPurpose = meta.defaultPurpose
                            stepIndex = 2
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("Use This Shape") }
                }
            }

            2 -> {
                val shapeMeta = FieldbookEngine.shapeMeta(chosenShape)
                FieldbookShapePreviewCard(
                    shapeId = shapeMeta.id,
                    title = shapeMeta.label,
                    snippet = shapeMeta.oneLineHint,
                    compact = true
                )

                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it
                        if (titleError != null) titleError = null
                    },
                    label = { Text("Guide title") },
                    placeholder = { Text("e.g., Weeknight Lentil Dal or Calming Conversation") },
                    isError = titleError != null,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                titleError?.let { err ->
                    Text(err, color = style.danger, style = MaterialTheme.typography.labelSmall)
                }

                if (selectedIntentKey == "other") {
                    Text("Pick Sections to Include", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = style.emberText)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        FieldbookEngine.CUSTOM_SECTION_OPTIONS.forEach { (key, lbl) ->
                            val on = key in customSections
                            CairnSelectChip(
                                label = lbl,
                                selected = on,
                                onClick = {
                                    customSections = if (on) (customSections - key) else (customSections + key).distinct()
                                },
                                isEmberHighlight = true
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = summary,
                    onValueChange = { summary = it },
                    label = { Text("Quick summary or key takeaway (optional)") },
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Change Template (Optional)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = style.text2)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    FieldbookEngine.SHAPE_CATALOG.forEach { sm ->
                        CairnSelectChip(
                            label = sm.label,
                            selected = chosenShape == sm.id,
                            onClick = {
                                chosenShape = sm.id
                                chosenPurpose = sm.defaultPurpose
                            },
                            isEmberHighlight = true
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    CairnSecondaryButton(
                        onClick = { stepIndex = 0 },
                        modifier = Modifier.weight(1f)
                    ) { Text("Back") }
                    CairnPrimaryButton(
                        onClick = {
                            if (title.isBlank()) {
                                titleError = "Enter a short title first."
                            } else {
                                stepIndex = 3
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("Continue") }
                }
            }

            3 -> {
                Text(
                    "Tag moments, people, places, or projects so this surfaces right when needed — or skip this.",
                    style = MaterialTheme.typography.bodySmall,
                    color = style.text2
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    FieldbookEngine.CONTEXT_CATEGORY_SUGGESTIONS.forEach { (cat, _) ->
                        val active = cat in contextTags
                        CairnSelectChip(
                            label = cat,
                            selected = active,
                            onClick = {
                                contextTags = if (active) contextTags - cat else contextTags + cat
                            },
                            isEmberHighlight = true
                        )
                    }
                }
                OutlinedTextField(
                    value = whenToUse,
                    onValueChange = { whenToUse = it },
                    label = { Text("Trigger or moment (optional)") },
                    placeholder = { Text("e.g., Right before a tricky budget check-in") },
                    modifier = Modifier.fillMaxWidth()
                )
                if (collections.isNotEmpty()) {
                    Text("Save into Collection (Optional)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = style.text2)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        CairnSelectChip(
                            label = "No folder yet",
                            selected = collectionId.isBlank(),
                            onClick = { collectionId = "" }
                        )
                        collections.forEach { col ->
                            CairnSelectChip(
                                label = col.name,
                                selected = collectionId == col.id,
                                onClick = { collectionId = col.id },
                                isEmberHighlight = true
                            )
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    CairnSecondaryButton(onClick = { stepIndex = 2 }, modifier = Modifier.weight(0.8f)) {
                        Text("Back")
                    }
                    CairnSecondaryButton(onClick = { stepIndex = 4 }, modifier = Modifier.weight(0.9f)) {
                        Text("Skip")
                    }
                    CairnPrimaryButton(onClick = { stepIndex = 4 }, modifier = Modifier.weight(1.1f)) {
                        Text("Continue")
                    }
                }
            }

            else -> {
                Text(
                    "Should Cairn gently remind you to revisit this? Most checklists and recipes don't need reminders.",
                    style = MaterialTheme.typography.bodySmall,
                    color = style.text2
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        "none" to "No reminders",
                        "interval_days" to "Every N days",
                        "weekdays_times" to "Weekdays",
                        "one_off_date" to "One-off date"
                    ).forEach { (id, lbl) ->
                        CairnSelectChip(
                            label = lbl,
                            selected = reminderMode == id,
                            onClick = { reminderMode = id },
                            isEmberHighlight = true
                        )
                    }
                }
                if (reminderMode == "interval_days") {
                    OutlinedTextField(
                        value = reminderIntervalDays,
                        onValueChange = { reminderIntervalDays = it.filter(Char::isDigit).take(3) },
                        label = { Text("Repeat every N days") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    CairnSecondaryButton(onClick = { stepIndex = 3 }, modifier = Modifier.weight(0.9f)) {
                        Text("Back")
                    }
                    CairnSecondaryButton(
                        onClick = {
                            val created = buildInitialGuide(
                                title = title,
                                whenToUse = whenToUse,
                                summary = summary,
                                shape = chosenShape,
                                purpose = chosenPurpose,
                                collectionId = collectionId.ifBlank { null },
                                contextTags = contextTags,
                                customSections = if (selectedIntentKey == "other") customSections else emptyList(),
                                reminderMode = reminderMode,
                                reminderIntervalDays = (reminderIntervalDays.toIntOrNull() ?: 7).coerceIn(1, 365)
                            )
                            onCreateGuide(created, false)
                        },
                        modifier = Modifier.weight(1.1f)
                    ) { Text("Save Guide") }
                }
                CairnPrimaryButton(
                    onClick = {
                        val created = buildInitialGuide(
                            title = title,
                            whenToUse = whenToUse,
                            summary = summary,
                            shape = chosenShape,
                            purpose = chosenPurpose,
                            collectionId = collectionId.ifBlank { null },
                            contextTags = contextTags,
                            customSections = if (selectedIntentKey == "other") customSections else emptyList(),
                            reminderMode = reminderMode,
                            reminderIntervalDays = (reminderIntervalDays.toIntOrNull() ?: 7).coerceIn(1, 365)
                        )
                        onCreateGuide(created, true)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Save & Fill Details") }
            }
        }
    }
}

private fun buildInitialGuide(
    title: String,
    whenToUse: String,
    summary: String,
    shape: String,
    purpose: String,
    collectionId: String?,
    contextTags: List<String>,
    customSections: List<String>,
    reminderMode: String,
    reminderIntervalDays: Int
): FieldbookGuide {
    val nowMs = System.currentTimeMillis()
    val today = DateTimeUtils.todayStr()
    return FieldbookGuide(
        id = "fb_$nowMs",
        title = title.trim(),
        purpose = purpose,
        shape = shape,
        summary = summary.trim(),
        whenToUse = whenToUse.trim(),
        collectionId = collectionId,
        contextTags = contextTags,
        customSections = customSections,
        rememberCard = if (shape == FieldbookShapeIds.REMEMBER_CARD) FieldbookRememberBlock(whatToRemember = summary.trim()) else null,
        recipe = if (shape == FieldbookShapeIds.RECIPE) FieldbookRecipeBlock() else null,
        situation = if (shape == FieldbookShapeIds.SITUATION_GUIDE) FieldbookSituationBlock() else null,
        decision = if (shape == FieldbookShapeIds.DECISION_GUIDE) FieldbookDecisionBlock() else null,
        troubleshoot = if (shape == FieldbookShapeIds.TROUBLESHOOTING_GUIDE) FieldbookTroubleshootBlock() else null,
        skillPath = if (shape == FieldbookShapeIds.SKILL_PATH) FieldbookSkillPathBlock() else null,
        referenceGuide = if (shape == FieldbookShapeIds.REFERENCE_GUIDE) FieldbookReferenceBlock(coreInfo = summary.trim()) else null,
        projectGuide = if (shape == FieldbookShapeIds.PROJECT_GUIDE) FieldbookProjectBlock(outcome = summary.trim()) else null,
        reminder = FieldbookReminderConfig(
            mode = reminderMode,
            intervalDays = reminderIntervalDays,
            nextDueDate = if (reminderMode == "interval_days") DateTimeUtils.addDays(today, reminderIntervalDays) else if (reminderMode == "one_off_date") today else null,
            oneOffDate = if (reminderMode == "one_off_date") today else null,
            weekdays = if (reminderMode == "weekdays_times") listOf(1, 3, 5) else emptyList(),
            reviewBehavior = FieldbookEngine.shapeMeta(shape).recommendedReviewBehavior
        ),
        createdAtMs = nowMs,
        updatedAtMs = nowMs
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FieldbookQuickMemoryDialog(
    collections: List<FieldbookCollection>,
    onSave: (FieldbookGuide) -> Unit,
    onDismiss: () -> Unit
) {
    val style = LocalSanctuaryStyle.current
    var title by rememberSaveable { mutableStateOf("") }
    var whatToRemember by rememberSaveable { mutableStateOf("") }
    var whyItMatters by rememberSaveable { mutableStateOf("") }
    var recallCue by rememberSaveable { mutableStateOf("") }
    var personalExample by rememberSaveable { mutableStateOf("") }
    var whenToUse by rememberSaveable { mutableStateOf("") }
    var collectionId by rememberSaveable { mutableStateOf("") }
    var showExtras by rememberSaveable { mutableStateOf(false) }
    var formError by remember { mutableStateOf<String?>(null) }

    FieldbookModalShell(onDismiss = onDismiss) {
        Text(
            "Quick Memory Card",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            color = style.text,
            modifier = Modifier.semantics { heading() }
        )
        Text(
            "Save one useful ratio, phrase, cue, or insight in seconds.",
            style = MaterialTheme.typography.bodySmall,
            color = style.text2
        )
        OutlinedTextField(
            value = title,
            onValueChange = {
                title = it
                if (formError != null) formError = null
            },
            label = { Text("What do you want to remember?") },
            isError = formError != null && title.isBlank(),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = whatToRemember,
            onValueChange = {
                whatToRemember = it
                if (formError != null) formError = null
            },
            label = { Text("The key detail or answer") },
            isError = formError != null && whatToRemember.isBlank(),
            modifier = Modifier.fillMaxWidth()
        )

        CairnSecondaryButton(
            onClick = { showExtras = !showExtras },
            isActive = showExtras,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (showExtras) "Hide optional recall cues" else "+ Add why it matters, recall cue & example (optional)")
        }

        if (showExtras) {
            OutlinedTextField(
                value = whyItMatters,
                onValueChange = { whyItMatters = it },
                label = { Text("Why this matters") },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = recallCue,
                onValueChange = { recallCue = it },
                label = { Text("Quick mental cue") },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = personalExample,
                onValueChange = { personalExample = it },
                label = { Text("Personal real-life example") },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = whenToUse,
                onValueChange = { whenToUse = it },
                label = { Text("When to pull this up") },
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (collections.isNotEmpty()) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                CairnSelectChip(label = "No folder yet", selected = collectionId.isBlank(), onClick = { collectionId = "" })
                collections.forEach { col ->
                    CairnSelectChip(label = col.name, selected = collectionId == col.id, onClick = { collectionId = col.id }, isEmberHighlight = true)
                }
            }
        }
        formError?.let { err -> Text(err, color = style.danger, style = MaterialTheme.typography.labelSmall) }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            CairnSecondaryButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Cancel") }
            CairnPrimaryButton(
                onClick = {
                    if (title.isBlank() || whatToRemember.isBlank()) {
                        formError = "Enter both a title and the key detail."
                    } else {
                        val nowMs = System.currentTimeMillis()
                        onSave(
                            FieldbookGuide(
                                id = "fb_$nowMs",
                                title = title.trim(),
                                purpose = FieldbookPurposeIds.REMEMBER,
                                shape = FieldbookShapeIds.REMEMBER_CARD,
                                summary = whatToRemember.trim(),
                                whenToUse = whenToUse.trim(),
                                collectionId = collectionId.ifBlank { null },
                                estimatedMinutes = 2,
                                rememberCard = FieldbookRememberBlock(
                                    whatToRemember = whatToRemember.trim(),
                                    whyItMatters = whyItMatters.trim(),
                                    recallCue = recallCue.trim(),
                                    personalExample = personalExample.trim()
                                ),
                                reminder = FieldbookReminderConfig(mode = "none", reviewBehavior = "calm_refresh"),
                                createdAtMs = nowMs,
                                updatedAtMs = nowMs
                            )
                        )
                        onDismiss()
                    }
                },
                modifier = Modifier.weight(1f)
            ) { Text("Save Card") }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FieldbookGuideEditorDialog(
    initialGuide: FieldbookGuide,
    appState: AppState,
    onSave: (FieldbookGuide, String) -> Unit,
    onRestoreRevision: (revisionId: String) -> Unit,
    onDismiss: () -> Unit
) {
    val style = LocalSanctuaryStyle.current
    val allGuides = appState.fieldbookGuides.orEmpty()
    val collections = appState.fieldbookCollections.orEmpty()
    val skills = appState.nodes.filter { it.p != "0" && it.isArchived != true }
    val pathways = appState.becomingPathways.orEmpty().filter { it.status == "active" }

    var editorTab by rememberSaveable(initialGuide.id) { mutableStateOf("content") }
    var title by rememberSaveable(initialGuide.id) { mutableStateOf(initialGuide.title) }
    var shape by rememberSaveable(initialGuide.id) { mutableStateOf(initialGuide.shape) }
    var purpose by rememberSaveable(initialGuide.id) { mutableStateOf(initialGuide.purpose) }
    var summary by rememberSaveable(initialGuide.id) { mutableStateOf(initialGuide.summary) }
    var whenToUse by rememberSaveable(initialGuide.id) { mutableStateOf(initialGuide.whenToUse) }
    var collectionId by rememberSaveable(initialGuide.id) { mutableStateOf(initialGuide.collectionId ?: "") }
    var tagsText by rememberSaveable(initialGuide.id) { mutableStateOf(initialGuide.tags.joinToString(", ")) }
    var contextTags by rememberSaveable(initialGuide.id) { mutableStateOf(initialGuide.contextTags) }
    var estimatedMinutesStr by rememberSaveable(initialGuide.id) { mutableStateOf(initialGuide.estimatedMinutes.toString()) }
    var safetyCritical by rememberSaveable(initialGuide.id) { mutableStateOf(initialGuide.safetyCritical) }
    var sourceAttribution by rememberSaveable(initialGuide.id) { mutableStateOf(initialGuide.sourceAttribution) }
    var lastCheckedDate by rememberSaveable(initialGuide.id) { mutableStateOf(initialGuide.lastCheckedDate ?: "") }
    var referenceNotes by rememberSaveable(initialGuide.id) { mutableStateOf(initialGuide.referenceNotes) }

    // Structured Steps (no string-splitting hacks!)
    var steps by remember(initialGuide.id) { mutableStateOf(initialGuide.steps) }

    // Remember card structured fields
    var remWhat by rememberSaveable(initialGuide.id) { mutableStateOf(initialGuide.rememberCard?.whatToRemember ?: initialGuide.summary) }
    var remWhy by rememberSaveable(initialGuide.id) { mutableStateOf(initialGuide.rememberCard?.whyItMatters ?: "") }
    var remCue by rememberSaveable(initialGuide.id) { mutableStateOf(initialGuide.rememberCard?.recallCue ?: "") }
    var remExample by rememberSaveable(initialGuide.id) { mutableStateOf(initialGuide.rememberCard?.personalExample ?: "") }

    // Recipe structured fields
    var recipeServings by rememberSaveable(initialGuide.id) { mutableStateOf(initialGuide.recipe?.servings ?: "") }
    var recipePrepMin by rememberSaveable(initialGuide.id) { mutableStateOf((initialGuide.recipe?.prepMinutes ?: 5).toString()) }
    var recipeCookMin by rememberSaveable(initialGuide.id) { mutableStateOf((initialGuide.recipe?.cookMinutes ?: 15).toString()) }
    var recipeEquipment by remember(initialGuide.id) { mutableStateOf(initialGuide.recipe?.equipment.orEmpty()) }
    var recipeIngredients by remember(initialGuide.id) { mutableStateOf(initialGuide.recipe?.ingredients.orEmpty()) }
    var recipePrepFirst by remember(initialGuide.id) { mutableStateOf(initialGuide.recipe?.prepFirstSteps.orEmpty()) }
    var recipeHeatTiming by rememberSaveable(initialGuide.id) { mutableStateOf(initialGuide.recipe?.heatAndTiming ?: "") }
    var recipeSensory by remember(initialGuide.id) { mutableStateOf(initialGuide.recipe?.sensoryCues.orEmpty()) }
    var recipeSubs by remember(initialGuide.id) { mutableStateOf(initialGuide.recipe?.substitutions.orEmpty()) }
    var recipeStorage by rememberSaveable(initialGuide.id) { mutableStateOf(initialGuide.recipe?.storageNotes ?: "") }

    // Situation structured fields
    var sitIntention by rememberSaveable(initialGuide.id) { mutableStateOf(initialGuide.situation?.intention ?: "") }
    var sitNotice by remember(initialGuide.id) { mutableStateOf(initialGuide.situation?.whatToNotice.orEmpty()) }
    var sitBefore by remember(initialGuide.id) { mutableStateOf(initialGuide.situation?.beforeSteps.orEmpty()) }
    var sitDuring by remember(initialGuide.id) { mutableStateOf(initialGuide.situation?.duringSteps.orEmpty()) }
    var sitAfter by remember(initialGuide.id) { mutableStateOf(initialGuide.situation?.afterSteps.orEmpty()) }
    var sitSayAloud by remember(initialGuide.id) { mutableStateOf(initialGuide.situation?.sayAloudPhrases.orEmpty()) }
    var sitPrivatePrep by rememberSaveable(initialGuide.id) { mutableStateOf(initialGuide.situation?.privatePrepNotes ?: "") }
    var sitQuestions by remember(initialGuide.id) { mutableStateOf(initialGuide.situation?.questionsToAsk.orEmpty()) }
    var sitAvoid by remember(initialGuide.id) { mutableStateOf(initialGuide.situation?.avoidList.orEmpty()) }
    var sitBoundaryExit by rememberSaveable(initialGuide.id) { mutableStateOf(initialGuide.situation?.boundaryOrExit ?: "") }
    var sitUnsureBranch by rememberSaveable(initialGuide.id) { mutableStateOf(initialGuide.situation?.unsureBranch ?: "") }

    // Decision structured fields
    var decQuestion by rememberSaveable(initialGuide.id) { mutableStateOf(initialGuide.decision?.question ?: "") }
    var decPauseSigns by remember(initialGuide.id) { mutableStateOf(initialGuide.decision?.signsToPause.orEmpty()) }
    var decBranches by remember(initialGuide.id) { mutableStateOf(initialGuide.decision?.branches.orEmpty()) }
    var decOtherNote by rememberSaveable(initialGuide.id) { mutableStateOf(initialGuide.decision?.otherPathNote ?: "") }
    var decUnsureNote by rememberSaveable(initialGuide.id) { mutableStateOf(initialGuide.decision?.unsurePathNote ?: "") }

    // Troubleshoot structured fields
    var tsSafeChecks by remember(initialGuide.id) { mutableStateOf(initialGuide.troubleshoot?.firstSafeChecks.orEmpty()) }
    var tsCauses by remember(initialGuide.id) { mutableStateOf(initialGuide.troubleshoot?.causes.orEmpty()) }
    var tsStops by remember(initialGuide.id) { mutableStateOf(initialGuide.troubleshoot?.stopConditions.orEmpty()) }
    var tsAskHelp by rememberSaveable(initialGuide.id) { mutableStateOf(initialGuide.troubleshoot?.whenToAskHelp ?: "") }

    // Skill path structured fields
    var skillWhy by rememberSaveable(initialGuide.id) { mutableStateOf(initialGuide.skillPath?.whyItMatters ?: "") }
    var skillComfort by rememberSaveable(initialGuide.id) { mutableStateOf(initialGuide.skillPath?.currentComfort ?: "") }
    var skillMilestones by remember(initialGuide.id) { mutableStateOf(initialGuide.skillPath?.milestones.orEmpty()) }
    var skillRepsHint by rememberSaveable(initialGuide.id) { mutableStateOf(initialGuide.skillPath?.practiceRepsHint ?: "") }
    var skillSelfCheck by rememberSaveable(initialGuide.id) { mutableStateOf(initialGuide.skillPath?.selfCheckQuestion ?: "") }
    var skillExamples by remember(initialGuide.id) { mutableStateOf(initialGuide.skillPath?.examples.orEmpty()) }

    // Checklist structured fields
    var checklistItems by remember(initialGuide.id) { mutableStateOf(initialGuide.checklistItems) }
    var checklistGroups by remember(initialGuide.id) { mutableStateOf(initialGuide.checklistGroups) }

    // Reference guide structured fields
    var refCore by rememberSaveable(initialGuide.id) { mutableStateOf(initialGuide.referenceGuide?.coreInfo ?: initialGuide.referenceNotes) }
    var refDefinitions by remember(initialGuide.id) { mutableStateOf(initialGuide.referenceGuide?.definitions.orEmpty()) }
    var refExamples by remember(initialGuide.id) { mutableStateOf(initialGuide.referenceGuide?.examples.orEmpty()) }
    var refExceptions by remember(initialGuide.id) { mutableStateOf(initialGuide.referenceGuide?.exceptions.orEmpty()) }

    // Project guide structured fields
    var projOutcome by rememberSaveable(initialGuide.id) { mutableStateOf(initialGuide.projectGuide?.outcome ?: initialGuide.summary) }
    var projPhases by remember(initialGuide.id) { mutableStateOf(initialGuide.projectGuide?.phases.orEmpty()) }
    var projDependencies by remember(initialGuide.id) { mutableStateOf(initialGuide.projectGuide?.dependencies.orEmpty()) }
    var projCheckpoints by remember(initialGuide.id) { mutableStateOf(initialGuide.projectGuide?.checkpoints.orEmpty()) }
    var projReviewDate by rememberSaveable(initialGuide.id) { mutableStateOf(initialGuide.projectGuide?.reviewDate ?: "") }

    // Links
    var linkedGuideIds by rememberSaveable(initialGuide.id) { mutableStateOf(initialGuide.linkedGuideIds) }
    var linkedSkillIds by rememberSaveable(initialGuide.id) { mutableStateOf(initialGuide.linkedSkillIds) }
    var linkedPathwayIds by rememberSaveable(initialGuide.id) { mutableStateOf(initialGuide.linkedBecomingPathwayIds) }

    // Reminders
    var remMode by rememberSaveable(initialGuide.id) { mutableStateOf(initialGuide.reminder.mode) }
    var remWeekdays by rememberSaveable(initialGuide.id) { mutableStateOf(initialGuide.reminder.weekdays) }
    var remTime by rememberSaveable(initialGuide.id) { mutableStateOf(initialGuide.reminder.times.firstOrNull() ?: "09:00") }
    var remIntervalStr by rememberSaveable(initialGuide.id) { mutableStateOf(initialGuide.reminder.intervalDays.toString()) }
    var remOneOffDate by rememberSaveable(initialGuide.id) { mutableStateOf(initialGuide.reminder.oneOffDate ?: DateTimeUtils.todayStr()) }
    var remBehavior by rememberSaveable(initialGuide.id) { mutableStateOf(initialGuide.reminder.reviewBehavior) }
    var remQuietAware by rememberSaveable(initialGuide.id) { mutableStateOf(initialGuide.reminder.quietHoursAware) }

    var validationError by remember { mutableStateOf<String?>(null) }

    val candidateSubGuides = remember(allGuides, initialGuide.id) {
        allGuides.filter { cand ->
            cand.id != initialGuide.id && !cand.archived &&
                FieldbookEngine.canLinkChildGuide(allGuides, initialGuide.id, cand.id)
        }
    }

    FieldbookModalShell(onDismiss = onDismiss) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Edit Fieldbook Guide",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                color = style.text,
                modifier = Modifier
                    .weight(1f)
                    .semantics { heading() }
            )
            IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                Icon(CairnIcons.X, contentDescription = "Close editor", tint = style.text2)
            }
        }

        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(
                "content" to "Guide & Shape",
                "links" to "Reuse & Links",
                "reminder" to "Keep Fresh",
                "history" to "Versions (${initialGuide.revisions.size})"
            ).forEach { (id, lbl) ->
                val active = editorTab == id
                CairnSelectChip(
                    label = lbl,
                    selected = active,
                    onClick = { editorTab = id },
                    isEmberHighlight = true,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .semantics {
                            role = Role.Tab
                            selected = active
                        }
                )
            }
        }

        when (editorTab) {
            "content" -> {
                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it
                        if (validationError != null) validationError = null
                    },
                    label = { Text("Title") },
                    isError = validationError != null && title.isBlank(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = whenToUse,
                    onValueChange = { whenToUse = it },
                    label = { Text("When will you want to use this?") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = summary,
                    onValueChange = { summary = it },
                    label = { Text("Quick overview / summary") },
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Change Shape / Template", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = style.emberText)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    FieldbookEngine.SHAPE_CATALOG.forEach { sm ->
                        CairnSelectChip(
                            label = sm.label,
                            selected = shape == sm.id,
                            onClick = {
                                shape = sm.id
                                purpose = sm.defaultPurpose
                            },
                            isEmberHighlight = true
                        )
                    }
                }

                Text("Purpose", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = style.text2)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    FieldbookEngine.PURPOSE_CATALOG.forEach { pm ->
                        CairnSelectChip(
                            label = pm.label,
                            selected = purpose == pm.id,
                            onClick = { purpose = pm.id },
                            isEmberHighlight = true
                        )
                    }
                }

                Text("Contexts (Situations, People, Places)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = style.text2)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    FieldbookEngine.CONTEXT_CATEGORY_SUGGESTIONS.forEach { (cat, _) ->
                        val active = cat in contextTags
                        CairnSelectChip(
                            label = cat,
                            selected = active,
                            onClick = {
                                contextTags = if (active) contextTags - cat else contextTags + cat
                            },
                            isEmberHighlight = true
                        )
                    }
                }

                HorizontalDivider(color = style.line)

                when (shape) {
                    FieldbookShapeIds.REMEMBER_CARD -> {
                        OutlinedTextField(value = remWhat, onValueChange = { remWhat = it }, label = { Text("Core thing to remember") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = remWhy, onValueChange = { remWhy = it }, label = { Text("Why it matters") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = remCue, onValueChange = { remCue = it }, label = { Text("Recall cue / trigger") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = remExample, onValueChange = { remExample = it }, label = { Text("Personal real-life example") }, modifier = Modifier.fillMaxWidth())
                    }

                    FieldbookShapeIds.RECIPE -> {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = recipeServings, onValueChange = { recipeServings = it }, label = { Text("Servings") }, singleLine = true, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = recipePrepMin, onValueChange = { recipePrepMin = it.filter(Char::isDigit).take(3) }, label = { Text("Prep min") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(0.7f))
                            OutlinedTextField(value = recipeCookMin, onValueChange = { recipeCookMin = it.filter(Char::isDigit).take(3) }, label = { Text("Cook min") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(0.7f))
                        }

                        StructuredIngredientListEditor(
                            ingredients = recipeIngredients,
                            onChange = { recipeIngredients = it }
                        )
                        StructuredStringListEditor("EQUIPMENT NEEDED", recipeEquipment, "Add pot, pan or tool") { recipeEquipment = it }
                        StructuredStringListEditor("PREP FIRST (BEFORE HEAT)", recipePrepFirst, "e.g., Chop onions & measure spices") { recipePrepFirst = it }
                        StructuredStepsListEditor(
                            header = "COOKING ORDER STEPS",
                            steps = steps,
                            candidateSubGuides = candidateSubGuides,
                            onChange = { steps = it }
                        )
                        OutlinedTextField(value = recipeHeatTiming, onValueChange = { recipeHeatTiming = it }, label = { Text("Heat & timing notes") }, modifier = Modifier.fillMaxWidth())
                        StructuredStringListEditor("SENSORY CUES (SMELL / TEXTURE / SOUND)", recipeSensory, "e.g., Fragrant, thick gloss") { recipeSensory = it }
                        StructuredStringListEditor("SUBSTITUTIONS", recipeSubs, "e.g., Use cumin if out of nigella") { recipeSubs = it }
                        OutlinedTextField(value = recipeStorage, onValueChange = { recipeStorage = it }, label = { Text("Storage & reheating notes") }, modifier = Modifier.fillMaxWidth())
                    }

                    FieldbookShapeIds.SITUATION_GUIDE -> {
                        OutlinedTextField(value = sitIntention, onValueChange = { sitIntention = it }, label = { Text("Steady intention for this situation") }, modifier = Modifier.fillMaxWidth())
                        StructuredStringListEditor("WHAT TO NOTICE FIRST", sitNotice, "e.g., Notice shoulder tension or rushing") { sitNotice = it }
                        StructuredStringListEditor("BEFORE INTERACTION", sitBefore, "Step before you enter") { sitBefore = it }
                        StructuredStringListEditor("WORDS YOU CAN SAY ALOUD", sitSayAloud, "Clear phrase to keep handy") { sitSayAloud = it }
                        StructuredStringListEditor("DURING INTERACTION", sitDuring, "Cue during the moment") { sitDuring = it }
                        StructuredStringListEditor("HELPFUL QUESTIONS TO ASK", sitQuestions, "Open question to ask") { sitQuestions = it }
                        StructuredStringListEditor("WHAT TO AVOID", sitAvoid, "Pattern to steer away from") { sitAvoid = it }
                        StructuredStringListEditor("AFTER INTERACTION", sitAfter, "Decompression or follow-up") { sitAfter = it }
                        OutlinedTextField(value = sitPrivatePrep, onValueChange = { sitPrivatePrep = it }, label = { Text("Private prep reminders (hidden unless opened & omitted on export)") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = sitBoundaryExit, onValueChange = { sitBoundaryExit = it }, label = { Text("Boundary or calm exit line") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = sitUnsureBranch, onValueChange = { sitUnsureBranch = it }, label = { Text("If unsure in the moment") }, modifier = Modifier.fillMaxWidth())
                    }

                    FieldbookShapeIds.DECISION_GUIDE -> {
                        OutlinedTextField(value = decQuestion, onValueChange = { decQuestion = it }, label = { Text("Core decision question") }, modifier = Modifier.fillMaxWidth())
                        StructuredStringListEditor("SIGNS TO PAUSE BEFORE DECIDING", decPauseSigns, "e.g., Hungry, rushed, or missing facts") { decPauseSigns = it }
                        StructuredDecisionBranchesEditor(
                            branches = decBranches,
                            candidateSubGuides = candidateSubGuides,
                            onChange = { decBranches = it }
                        )
                        OutlinedTextField(value = decOtherNote, onValueChange = { decOtherNote = it }, label = { Text("'Other' path fallback") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = decUnsureNote, onValueChange = { decUnsureNote = it }, label = { Text("'I'm not sure' path") }, modifier = Modifier.fillMaxWidth())
                    }

                    FieldbookShapeIds.TROUBLESHOOTING_GUIDE -> {
                        StructuredStringListEditor("FIRST SAFE CHECKS", tsSafeChecks, "e.g., Check breaker before touching wires") { tsSafeChecks = it }
                        StructuredTroubleshootCausesEditor(
                            causes = tsCauses,
                            candidateSubGuides = candidateSubGuides,
                            onChange = { tsCauses = it }
                        )
                        StructuredStringListEditor("STOP CONDITIONS (SAFETY TRIGGERS)", tsStops, "When to halt immediately") { tsStops = it }
                        OutlinedTextField(value = tsAskHelp, onValueChange = { tsAskHelp = it }, label = { Text("When to ask a pro or trusted helper") }, modifier = Modifier.fillMaxWidth())
                    }

                    FieldbookShapeIds.SKILL_PATH -> {
                        OutlinedTextField(value = skillWhy, onValueChange = { skillWhy = it }, label = { Text("Why this skill matters to you") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = skillComfort, onValueChange = { skillComfort = it }, label = { Text("Where you feel comfortable right now") }, modifier = Modifier.fillMaxWidth())
                        StructuredStringListEditor("MILESTONES TO PRACTISE", skillMilestones, "e.g., Hold steady knife grip for 5 min") { skillMilestones = it }
                        OutlinedTextField(value = skillRepsHint, onValueChange = { skillRepsHint = it }, label = { Text("Practice rhythm / rep hint") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = skillSelfCheck, onValueChange = { skillSelfCheck = it }, label = { Text("Self-check question after a session") }, modifier = Modifier.fillMaxWidth())
                        StructuredStringListEditor("GOOD EXAMPLES", skillExamples, "Concrete example or cue") { skillExamples = it }
                        StructuredStepsListEditor(
                            header = "PRACTICE DRILL STEPS",
                            steps = steps,
                            candidateSubGuides = candidateSubGuides,
                            onChange = { steps = it }
                        )
                    }

                    FieldbookShapeIds.CHECKLIST -> {
                        StructuredStringListEditor("CHECKLIST ITEMS", checklistItems, "e.g., Keys, ID, water bottle") { checklistItems = it }
                        StructuredChecklistGroupsEditor(
                            groups = checklistGroups,
                            onChange = { checklistGroups = it }
                        )
                    }

                    FieldbookShapeIds.REFERENCE_GUIDE -> {
                        OutlinedTextField(value = refCore, onValueChange = { refCore = it }, label = { Text("Trusted core reference") }, modifier = Modifier.fillMaxWidth())
                        StructuredStringListEditor("KEY DEFINITIONS / RULES", refDefinitions, "Definition or rule") { refDefinitions = it }
                        StructuredStringListEditor("EXAMPLES", refExamples, "Practical example") { refExamples = it }
                        StructuredStringListEditor("EXCEPTIONS & EDGE CASES", refExceptions, "When this rule does not apply") { refExceptions = it }
                    }

                    FieldbookShapeIds.PROJECT_GUIDE -> {
                        OutlinedTextField(value = projOutcome, onValueChange = { projOutcome = it }, label = { Text("Finished outcome") }, modifier = Modifier.fillMaxWidth())
                        StructuredProjectPhasesEditor(
                            phases = projPhases,
                            candidateSubGuides = candidateSubGuides,
                            onChange = { projPhases = it }
                        )
                        StructuredStringListEditor("DEPENDENCIES", projDependencies, "What must be ready first") { projDependencies = it }
                        StructuredStringListEditor("CHECKPOINTS", projCheckpoints, "Milestone sign to verify") { projCheckpoints = it }
                        OutlinedTextField(value = projReviewDate, onValueChange = { projReviewDate = it }, label = { Text("Review date YYYY-MM-DD (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        StructuredStepsListEditor(
                            header = "TOP-LEVEL STEPS (OPTIONAL)",
                            steps = steps,
                            candidateSubGuides = candidateSubGuides,
                            onChange = { steps = it }
                        )
                    }

                    else -> {
                        StructuredStepsListEditor(
                            header = "STEP-BY-STEP SEQUENCE",
                            steps = steps,
                            candidateSubGuides = candidateSubGuides,
                            onChange = { steps = it }
                        )
                        OutlinedTextField(value = referenceNotes, onValueChange = { referenceNotes = it }, label = { Text("Reference / safety notes") }, modifier = Modifier.fillMaxWidth())
                    }
                }

                HorizontalDivider(color = style.line)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = estimatedMinutesStr,
                        onValueChange = { estimatedMinutesStr = it.filter(Char::isDigit).take(3) },
                        label = { Text("Est. minutes") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(0.8f)
                    )
                    OutlinedTextField(
                        value = tagsText,
                        onValueChange = { tagsText = it },
                        label = { Text("Tags (comma separated)") },
                        singleLine = true,
                        modifier = Modifier.weight(1.2f)
                    )
                }

                if (collections.isNotEmpty()) {
                    Text("Collection", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = style.text2)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        CairnSelectChip(label = "No folder yet", selected = collectionId.isBlank(), onClick = { collectionId = "" })
                        collections.forEach { col ->
                            CairnSelectChip(label = col.name, selected = collectionId == col.id, onClick = { collectionId = col.id }, isEmberHighlight = true)
                        }
                    }
                }

                HorizontalDivider(color = style.line)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Safety-critical or source-verified", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = style.text)
                        Text("Surfaces source attribution & last-checked date prominently.", style = MaterialTheme.typography.labelSmall, color = style.text2)
                    }
                    CairnSwitch(checked = safetyCritical, onCheckedChange = { safetyCritical = it }, contentDescriptionLabel = "Safety critical guide")
                }
                OutlinedTextField(value = sourceAttribution, onValueChange = { sourceAttribution = it }, label = { Text("Source / reference attribution (optional)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = lastCheckedDate, onValueChange = { lastCheckedDate = it }, label = { Text("Last checked YYYY-MM-DD (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }

            "links" -> {
                Text(
                    text = "Link reusable guides by reference — edits to the source guide update everywhere automatically without copying.",
                    style = MaterialTheme.typography.bodySmall,
                    color = style.text2
                )
                Text("Reusable Sub-Guides", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = style.emberText)
                if (candidateSubGuides.isEmpty()) {
                    Text("Create another guide first to embed it by reference.", style = MaterialTheme.typography.bodySmall, color = style.text2)
                } else {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        candidateSubGuides.forEach { cand ->
                            val isLinked = cand.id in linkedGuideIds
                            CairnSelectChip(
                                label = cand.title,
                                selected = isLinked,
                                onClick = {
                                    linkedGuideIds = if (isLinked) linkedGuideIds - cand.id else linkedGuideIds + cand.id
                                },
                                isEmberHighlight = true
                            )
                        }
                    }
                }

                if (skills.isNotEmpty()) {
                    Text("Link to Skills & Habits", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = style.text2)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        skills.take(12).forEach { sk ->
                            val isLinked = sk.id in linkedSkillIds
                            CairnSelectChip(
                                label = sk.n,
                                selected = isLinked,
                                onClick = {
                                    linkedSkillIds = if (isLinked) linkedSkillIds - sk.id else linkedSkillIds + sk.id
                                },
                                isEmberHighlight = true
                            )
                        }
                    }
                }

                if (pathways.isNotEmpty()) {
                    Text("Link to Becoming Pathways", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = style.text2)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        pathways.forEach { bp ->
                            val isLinked = bp.id in linkedPathwayIds
                            CairnSelectChip(
                                label = bp.domainName,
                                selected = isLinked,
                                onClick = {
                                    linkedPathwayIds = if (isLinked) linkedPathwayIds - bp.id else linkedPathwayIds + bp.id
                                },
                                isEmberHighlight = true
                            )
                        }
                    }
                }
            }

            "reminder" -> {
                Text(
                    text = "Keep this fresh — choose gentle schedules or leave reminders off.",
                    style = MaterialTheme.typography.bodySmall,
                    color = style.text2
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        "none" to "No reminders",
                        "weekdays_times" to "Weekdays & time",
                        "interval_days" to "Every N days",
                        "one_off_date" to "One-off date"
                    ).forEach { (id, lbl) ->
                        CairnSelectChip(label = lbl, selected = remMode == id, onClick = { remMode = id }, isEmberHighlight = true)
                    }
                }

                if (remMode == "weekdays_times") {
                    val days = listOf(1 to "Mon", 2 to "Tue", 3 to "Wed", 4 to "Thu", 5 to "Fri", 6 to "Sat", 0 to "Sun")
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        days.forEach { (dow, lbl) ->
                            val on = dow in remWeekdays
                            CairnSelectChip(
                                label = lbl,
                                selected = on,
                                onClick = { remWeekdays = if (on) remWeekdays - dow else (remWeekdays + dow).distinct() },
                                isEmberHighlight = true
                            )
                        }
                    }
                    OutlinedTextField(value = remTime, onValueChange = { remTime = it }, label = { Text("Preferred time HH:mm") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                } else if (remMode == "interval_days") {
                    OutlinedTextField(
                        value = remIntervalStr,
                        onValueChange = { remIntervalStr = it.filter(Char::isDigit).take(3) },
                        label = { Text("Repeat every how many days") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else if (remMode == "one_off_date") {
                    OutlinedTextField(value = remOneOffDate, onValueChange = { remOneOffDate = it }, label = { Text("Date YYYY-MM-DD") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }

                if (remMode != "none") {
                    Text("Review Style for This Knowledge", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = style.text2)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            "calm_refresh" to "Calm check-in",
                            "rehearse" to "Practise / rehearse",
                            "check_source" to "Verify accuracy",
                            "teach_back" to "Explain back"
                        ).forEach { (id, lbl) ->
                            CairnSelectChip(label = lbl, selected = remBehavior == id, onClick = { remBehavior = id }, isEmberHighlight = true)
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Respect Quiet Hours", style = MaterialTheme.typography.bodySmall, color = style.text)
                        CairnSwitch(checked = remQuietAware, onCheckedChange = { remQuietAware = it }, contentDescriptionLabel = "Respect quiet hours")
                    }
                }
            }

            "history" -> {
                if (initialGuide.revisions.isEmpty()) {
                    Text("No earlier snapshots yet. Saving edits automatically keeps up to 10 snapshots you can restore.", style = MaterialTheme.typography.bodySmall, color = style.text2)
                } else {
                    initialGuide.revisions.forEach { rev ->
                        val dateLabel = remember(rev.editedAtMs) {
                            if (rev.editedAtMs > 0L) DateTimeUtils.formatEpochToLocalDate(rev.editedAtMs) else ""
                        }
                        CairnSunkenBox {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(rev.title.ifBlank { "Snapshot" }, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodySmall, color = style.text)
                                    Text(
                                        listOfNotNull(dateLabel.ifBlank { null }, rev.note.ifBlank { null }, "${rev.steps.size} steps").joinToString(" · "),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = CairnMonoFamily,
                                        color = style.text2
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                CairnSecondaryButton(
                                    onClick = {
                                        onRestoreRevision(rev.id)
                                        onDismiss()
                                    },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                ) { Text("Restore", style = MaterialTheme.typography.labelSmall) }
                            }
                        }
                    }
                }
            }
        }

        validationError?.let { err ->
            Text(err, color = style.danger, style = MaterialTheme.typography.labelSmall)
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            CairnSecondaryButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Cancel") }
            CairnPrimaryButton(
                onClick = {
                    if (title.isBlank()) {
                        validationError = "Give this guide a title before saving."
                        editorTab = "content"
                    } else {
                        val today = DateTimeUtils.todayStr()
                        val intervalDays = (remIntervalStr.toIntOrNull() ?: 7).coerceIn(1, 365)
                        val updatedRemNextDue = when (remMode) {
                            "interval_days" -> initialGuide.reminder.nextDueDate ?: DateTimeUtils.addDays(today, intervalDays)
                            "one_off_date" -> remOneOffDate.ifBlank { today }
                            "weekdays_times" -> initialGuide.reminder.nextDueDate ?: today
                            else -> null
                        }
                        val updatedRemember = if (shape == FieldbookShapeIds.REMEMBER_CARD) {
                            (initialGuide.rememberCard ?: FieldbookRememberBlock()).copy(
                                whatToRemember = remWhat.trim(),
                                whyItMatters = remWhy.trim(),
                                recallCue = remCue.trim(),
                                personalExample = remExample.trim()
                            )
                        } else initialGuide.rememberCard

                        val updatedRecipe = if (shape == FieldbookShapeIds.RECIPE) {
                            FieldbookRecipeBlock(
                                servings = recipeServings.trim(),
                                prepMinutes = (recipePrepMin.toIntOrNull() ?: 5).coerceIn(0, 480),
                                cookMinutes = (recipeCookMin.toIntOrNull() ?: 15).coerceIn(0, 720),
                                equipment = recipeEquipment.map { it.trim() }.filter { it.isNotEmpty() },
                                ingredients = recipeIngredients.filter { it.name.isNotBlank() },
                                prepFirstSteps = recipePrepFirst.map { it.trim() }.filter { it.isNotEmpty() },
                                heatAndTiming = recipeHeatTiming.trim(),
                                sensoryCues = recipeSensory.map { it.trim() }.filter { it.isNotEmpty() },
                                substitutions = recipeSubs.map { it.trim() }.filter { it.isNotEmpty() },
                                storageNotes = recipeStorage.trim()
                            )
                        } else initialGuide.recipe

                        val updatedSituation = if (shape == FieldbookShapeIds.SITUATION_GUIDE) {
                            (initialGuide.situation ?: FieldbookSituationBlock()).copy(
                                intention = sitIntention.trim(),
                                whatToNotice = sitNotice.map { it.trim() }.filter { it.isNotEmpty() },
                                beforeSteps = sitBefore.map { it.trim() }.filter { it.isNotEmpty() },
                                duringSteps = sitDuring.map { it.trim() }.filter { it.isNotEmpty() },
                                afterSteps = sitAfter.map { it.trim() }.filter { it.isNotEmpty() },
                                sayAloudPhrases = sitSayAloud.map { it.trim() }.filter { it.isNotEmpty() },
                                privatePrepNotes = sitPrivatePrep.trim(),
                                questionsToAsk = sitQuestions.map { it.trim() }.filter { it.isNotEmpty() },
                                avoidList = sitAvoid.map { it.trim() }.filter { it.isNotEmpty() },
                                boundaryOrExit = sitBoundaryExit.trim(),
                                unsureBranch = sitUnsureBranch.trim()
                            )
                        } else initialGuide.situation

                        val updatedDecision = if (shape == FieldbookShapeIds.DECISION_GUIDE) {
                            (initialGuide.decision ?: FieldbookDecisionBlock()).copy(
                                question = decQuestion.trim(),
                                signsToPause = decPauseSigns.map { it.trim() }.filter { it.isNotEmpty() },
                                branches = decBranches.filter { it.conditionLabel.isNotBlank() || it.chosenPath.isNotBlank() },
                                otherPathNote = decOtherNote.trim(),
                                unsurePathNote = decUnsureNote.trim()
                            )
                        } else initialGuide.decision

                        val updatedTroubleshoot = if (shape == FieldbookShapeIds.TROUBLESHOOTING_GUIDE) {
                            FieldbookTroubleshootBlock(
                                firstSafeChecks = tsSafeChecks.map { it.trim() }.filter { it.isNotEmpty() },
                                causes = tsCauses.filter { it.symptom.isNotBlank() || it.likelyCause.isNotBlank() },
                                stopConditions = tsStops.map { it.trim() }.filter { it.isNotEmpty() },
                                whenToAskHelp = tsAskHelp.trim()
                            )
                        } else initialGuide.troubleshoot

                        val updatedSkillPath = if (shape == FieldbookShapeIds.SKILL_PATH) {
                            (initialGuide.skillPath ?: FieldbookSkillPathBlock()).copy(
                                whyItMatters = skillWhy.trim(),
                                currentComfort = skillComfort.trim(),
                                milestones = skillMilestones.map { it.trim() }.filter { it.isNotEmpty() },
                                practiceRepsHint = skillRepsHint.trim(),
                                selfCheckQuestion = skillSelfCheck.trim(),
                                examples = skillExamples.map { it.trim() }.filter { it.isNotEmpty() }
                            )
                        } else initialGuide.skillPath

                        val updatedReference = if (shape == FieldbookShapeIds.REFERENCE_GUIDE) {
                            FieldbookReferenceBlock(
                                coreInfo = refCore.trim(),
                                definitions = refDefinitions.map { it.trim() }.filter { it.isNotEmpty() },
                                examples = refExamples.map { it.trim() }.filter { it.isNotEmpty() },
                                exceptions = refExceptions.map { it.trim() }.filter { it.isNotEmpty() }
                            )
                        } else initialGuide.referenceGuide

                        val updatedProject = if (shape == FieldbookShapeIds.PROJECT_GUIDE) {
                            (initialGuide.projectGuide ?: FieldbookProjectBlock()).copy(
                                outcome = projOutcome.trim(),
                                phases = projPhases.filter { it.title.isNotBlank() || it.linkedGuideIds.isNotEmpty() },
                                dependencies = projDependencies.map { it.trim() }.filter { it.isNotEmpty() },
                                checkpoints = projCheckpoints.map { it.trim() }.filter { it.isNotEmpty() },
                                reviewDate = projReviewDate.trim().ifBlank { null }
                            )
                        } else initialGuide.projectGuide

                        val updated = initialGuide.copy(
                            title = title.trim(),
                            shape = shape,
                            purpose = purpose,
                            summary = summary.trim().ifBlank {
                                if (shape == FieldbookShapeIds.REMEMBER_CARD) remWhat.trim() else ""
                            },
                            whenToUse = whenToUse.trim(),
                            collectionId = collectionId.ifBlank { null },
                            tags = tagsText.split(",").map { it.trim() }.filter { it.isNotEmpty() }.distinct(),
                            contextTags = contextTags,
                            estimatedMinutes = (estimatedMinutesStr.toIntOrNull() ?: 10).coerceIn(1, 360),
                            steps = steps.filter { it.title.isNotBlank() || it.subGuideId != null },
                            checklistItems = checklistItems.map { it.trim() }.filter { it.isNotEmpty() },
                            checklistGroups = checklistGroups.filter { it.groupTitle.isNotBlank() || it.items.isNotEmpty() },
                            referenceNotes = referenceNotes.trim(),
                            rememberCard = updatedRemember,
                            recipe = updatedRecipe,
                            situation = updatedSituation,
                            decision = updatedDecision,
                            troubleshoot = updatedTroubleshoot,
                            skillPath = updatedSkillPath,
                            referenceGuide = updatedReference,
                            projectGuide = updatedProject,
                            linkedGuideIds = linkedGuideIds,
                            linkedSkillIds = linkedSkillIds,
                            linkedBecomingPathwayIds = linkedPathwayIds,
                            safetyCritical = safetyCritical,
                            sourceAttribution = sourceAttribution.trim(),
                            lastCheckedDate = lastCheckedDate.trim().ifBlank { null },
                            reminder = FieldbookReminderConfig(
                                mode = remMode,
                                weekdays = remWeekdays,
                                times = listOf(remTime.ifBlank { "09:00" }),
                                intervalDays = intervalDays,
                                oneOffDate = remOneOffDate.ifBlank { null },
                                reviewBehavior = remBehavior,
                                nextDueDate = updatedRemNextDue,
                                lastRemindedDate = initialGuide.reminder.lastRemindedDate,
                                quietHoursAware = remQuietAware
                            )
                        )
                        onSave(updated, "Edited guide")
                        onDismiss()
                    }
                },
                modifier = Modifier.weight(1f)
            ) { Text("Save Changes") }
        }
    }
}

@Composable
private fun StructuredStringListEditor(
    header: String,
    items: List<String>,
    placeholder: String,
    onChange: (List<String>) -> Unit
) {
    val style = LocalSanctuaryStyle.current
    var draft by remember { mutableStateOf("") }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(header, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = style.text)
        items.forEachIndexed { idx, value ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                OutlinedTextField(
                    value = value,
                    onValueChange = { updated ->
                        onChange(items.mapIndexed { i, v -> if (i == idx) updated else v })
                    },
                    singleLine = false,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = { onChange(items.filterIndexed { i, _ -> i != idx }) },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(CairnIcons.Trash2, contentDescription = "Remove item", tint = style.danger)
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                placeholder = { Text(placeholder) },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            CairnSecondaryButton(
                onClick = {
                    if (draft.isNotBlank()) {
                        onChange(items + draft.trim())
                        draft = ""
                    }
                },
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
            ) { Text("+ Add") }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StructuredStepsListEditor(
    header: String,
    steps: List<FieldbookStep>,
    candidateSubGuides: List<FieldbookGuide>,
    onChange: (List<FieldbookStep>) -> Unit
) {
    val style = LocalSanctuaryStyle.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(header, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = style.emberText)
            CairnSecondaryButton(
                onClick = {
                    onChange(steps + FieldbookStep(id = "st_${System.currentTimeMillis()}_${steps.size}"))
                },
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
            ) { Text("+ Add Step") }
        }
        steps.forEachIndexed { idx, step ->
            CairnSunkenBox {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("STEP ${idx + 1}", style = MaterialTheme.typography.labelSmall, fontFamily = CairnMonoFamily, color = style.emberText)
                    Row {
                        IconButton(
                            onClick = {
                                if (idx in 1 until steps.size) {
                                    val mutable = steps.toMutableList()
                                    val cur = mutable.removeAt(idx)
                                    mutable.add(idx - 1, cur)
                                    onChange(mutable)
                                }
                            },
                            enabled = idx > 0,
                            modifier = Modifier.size(48.dp)
                        ) { Icon(CairnIcons.ArrowUp, contentDescription = "Move step up", tint = style.text2) }
                        IconButton(
                            onClick = { onChange(steps.filterIndexed { i, _ -> i != idx }) },
                            modifier = Modifier.size(48.dp)
                        ) { Icon(CairnIcons.Trash2, contentDescription = "Remove step", tint = style.danger) }
                    }
                }
                OutlinedTextField(
                    value = step.title,
                    onValueChange = { v -> onChange(steps.mapIndexed { i, s -> if (i == idx) s.copy(title = v) else s }) },
                    label = { Text("Step title") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = step.detail,
                    onValueChange = { v -> onChange(steps.mapIndexed { i, s -> if (i == idx) s.copy(detail = v) else s }) },
                    label = { Text("Details (optional)") },
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = step.estimatedSeconds?.toString().orEmpty(),
                        onValueChange = { v ->
                            val sec = v.filter(Char::isDigit).take(4).toIntOrNull()
                            onChange(steps.mapIndexed { i, s -> if (i == idx) s.copy(estimatedSeconds = sec) else s })
                        },
                        label = { Text("Timer sec") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(0.45f)
                    )
                    OutlinedTextField(
                        value = step.sensoryCue,
                        onValueChange = { v -> onChange(steps.mapIndexed { i, s -> if (i == idx) s.copy(sensoryCue = v) else s }) },
                        label = { Text("Look / cue") },
                        singleLine = true,
                        modifier = Modifier.weight(0.55f)
                    )
                }
                OutlinedTextField(
                    value = step.warningNote,
                    onValueChange = { v -> onChange(steps.mapIndexed { i, s -> if (i == idx) s.copy(warningNote = v) else s }) },
                    label = { Text("Warning / safety note (optional)") },
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Strict order required for this step", style = MaterialTheme.typography.bodySmall, color = style.text)
                    CairnSwitch(
                        checked = step.orderRequired,
                        onCheckedChange = { req -> onChange(steps.mapIndexed { i, s -> if (i == idx) s.copy(orderRequired = req) else s }) },
                        contentDescriptionLabel = "Step order required"
                    )
                }
                if (candidateSubGuides.isNotEmpty()) {
                    Text("REUSE SUB-GUIDE IN THIS STEP", style = MaterialTheme.typography.labelSmall, color = style.text2)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        CairnSelectChip(
                            label = "None",
                            selected = step.subGuideId == null,
                            onClick = { onChange(steps.mapIndexed { i, s -> if (i == idx) s.copy(subGuideId = null) else s }) }
                        )
                        candidateSubGuides.take(8).forEach { cand ->
                            CairnSelectChip(
                                label = cand.title,
                                selected = step.subGuideId == cand.id,
                                onClick = { onChange(steps.mapIndexed { i, s -> if (i == idx) s.copy(subGuideId = cand.id) else s }) },
                                isEmberHighlight = true
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StructuredIngredientListEditor(
    ingredients: List<FieldbookIngredient>,
    onChange: (List<FieldbookIngredient>) -> Unit
) {
    val style = LocalSanctuaryStyle.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Ingredients", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = style.emberText)
            CairnSecondaryButton(
                onClick = {
                    onChange(ingredients + FieldbookIngredient(id = "ing_${System.currentTimeMillis()}_${ingredients.size}"))
                },
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
            ) { Text("+ Add Ingredient") }
        }
        ingredients.forEachIndexed { idx, ing ->
            CairnSunkenBox {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = ing.amount,
                        onValueChange = { v -> onChange(ingredients.mapIndexed { i, item -> if (i == idx) item.copy(amount = v) else item }) },
                        label = { Text("Amt") },
                        singleLine = true,
                        modifier = Modifier.weight(0.32f)
                    )
                    OutlinedTextField(
                        value = ing.unit,
                        onValueChange = { v -> onChange(ingredients.mapIndexed { i, item -> if (i == idx) item.copy(unit = v) else item }) },
                        label = { Text("Unit") },
                        singleLine = true,
                        modifier = Modifier.weight(0.33f)
                    )
                    IconButton(
                        onClick = { onChange(ingredients.filterIndexed { i, _ -> i != idx }) },
                        modifier = Modifier.size(48.dp)
                    ) { Icon(CairnIcons.Trash2, contentDescription = "Remove ingredient", tint = style.danger) }
                }
                OutlinedTextField(
                    value = ing.name,
                    onValueChange = { v -> onChange(ingredients.mapIndexed { i, item -> if (i == idx) item.copy(name = v) else item }) },
                    label = { Text("Ingredient name") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = ing.prepFirstNote,
                    onValueChange = { v -> onChange(ingredients.mapIndexed { i, item -> if (i == idx) item.copy(prepFirstNote = v) else item }) },
                    label = { Text("Prep-first note (e.g., rinsed / diced)") },
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Optional ingredient", style = MaterialTheme.typography.bodySmall, color = style.text2)
                    CairnSwitch(
                        checked = ing.optional,
                        onCheckedChange = { opt -> onChange(ingredients.mapIndexed { i, item -> if (i == idx) item.copy(optional = opt) else item }) },
                        contentDescriptionLabel = "Optional ingredient"
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StructuredDecisionBranchesEditor(
    branches: List<FieldbookDecisionBranch>,
    candidateSubGuides: List<FieldbookGuide>,
    onChange: (List<FieldbookDecisionBranch>) -> Unit
) {
    val style = LocalSanctuaryStyle.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("If / Then Branches", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = style.emberText)
            CairnSecondaryButton(
                onClick = {
                    onChange(branches + FieldbookDecisionBranch(id = "br_${System.currentTimeMillis()}_${branches.size}"))
                },
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
            ) { Text("+ Add Branch") }
        }
        branches.forEachIndexed { idx, br ->
            CairnSunkenBox {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("BRANCH ${idx + 1}", style = MaterialTheme.typography.labelSmall, fontFamily = CairnMonoFamily, color = style.emberText)
                    IconButton(onClick = { onChange(branches.filterIndexed { i, _ -> i != idx }) }, modifier = Modifier.size(48.dp)) {
                        Icon(CairnIcons.Trash2, contentDescription = "Remove branch", tint = style.danger)
                    }
                }
                OutlinedTextField(
                    value = br.conditionLabel,
                    onValueChange = { v -> onChange(branches.mapIndexed { i, b -> if (i == idx) b.copy(conditionLabel = v) else b }) },
                    label = { Text("If condition...") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = br.chosenPath,
                    onValueChange = { v -> onChange(branches.mapIndexed { i, b -> if (i == idx) b.copy(chosenPath = v) else b }) },
                    label = { Text("Then do...") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = br.consequences,
                    onValueChange = { v -> onChange(branches.mapIndexed { i, b -> if (i == idx) b.copy(consequences = v) else b }) },
                    label = { Text("Watch-out / consequence (optional)") },
                    modifier = Modifier.fillMaxWidth()
                )
                if (candidateSubGuides.isNotEmpty()) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        CairnSelectChip(label = "No linked guide", selected = br.subGuideId == null, onClick = {
                            onChange(branches.mapIndexed { i, b -> if (i == idx) b.copy(subGuideId = null) else b })
                        })
                        candidateSubGuides.take(6).forEach { cand ->
                            CairnSelectChip(label = cand.title, selected = br.subGuideId == cand.id, onClick = {
                                onChange(branches.mapIndexed { i, b -> if (i == idx) b.copy(subGuideId = cand.id) else b })
                            }, isEmberHighlight = true)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StructuredTroubleshootCausesEditor(
    causes: List<FieldbookTroubleshootCause>,
    candidateSubGuides: List<FieldbookGuide>,
    onChange: (List<FieldbookTroubleshootCause>) -> Unit
) {
    val style = LocalSanctuaryStyle.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Symptoms & Likely Causes", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = style.emberText)
            CairnSecondaryButton(
                onClick = {
                    onChange(causes + FieldbookTroubleshootCause(id = "ts_${System.currentTimeMillis()}_${causes.size}"))
                },
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
            ) { Text("+ Add Cause") }
        }
        causes.forEachIndexed { idx, c ->
            CairnSunkenBox {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("CAUSE ${idx + 1}", style = MaterialTheme.typography.labelSmall, fontFamily = CairnMonoFamily, color = style.emberText)
                    IconButton(onClick = { onChange(causes.filterIndexed { i, _ -> i != idx }) }, modifier = Modifier.size(48.dp)) {
                        Icon(CairnIcons.Trash2, contentDescription = "Remove cause", tint = style.danger)
                    }
                }
                OutlinedTextField(
                    value = c.symptom,
                    onValueChange = { v -> onChange(causes.mapIndexed { i, item -> if (i == idx) item.copy(symptom = v) else item }) },
                    label = { Text("Symptom you notice") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = c.likelyCause,
                    onValueChange = { v -> onChange(causes.mapIndexed { i, item -> if (i == idx) item.copy(likelyCause = v) else item }) },
                    label = { Text("Likely cause") },
                    modifier = Modifier.fillMaxWidth()
                )
                StructuredStringListEditor(
                    header = "FIX STEPS",
                    items = c.fixSteps,
                    placeholder = "Add fix step"
                ) { nextFix ->
                    onChange(causes.mapIndexed { i, item -> if (i == idx) item.copy(fixSteps = nextFix) else item })
                }
                if (candidateSubGuides.isNotEmpty()) {
                    Text("LINKED FIX GUIDE", style = MaterialTheme.typography.labelSmall, color = style.text2)
                    FlowRowCompatSubGuidePicker(
                        selectedId = c.subGuideId,
                        candidates = candidateSubGuides,
                        onSelect = { id -> onChange(causes.mapIndexed { i, item -> if (i == idx) item.copy(subGuideId = id) else item }) }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FlowRowCompatSubGuidePicker(
    selectedId: String?,
    candidates: List<FieldbookGuide>,
    onSelect: (String?) -> Unit
) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        CairnSelectChip(label = "None", selected = selectedId == null, onClick = { onSelect(null) })
        candidates.take(6).forEach { cand ->
            CairnSelectChip(label = cand.title, selected = selectedId == cand.id, onClick = { onSelect(cand.id) }, isEmberHighlight = true)
        }
    }
}

@Composable
private fun StructuredChecklistGroupsEditor(
    groups: List<FieldbookChecklistGroup>,
    onChange: (List<FieldbookChecklistGroup>) -> Unit
) {
    val style = LocalSanctuaryStyle.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Grouped Sections (Optional)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = style.text)
            CairnSecondaryButton(
                onClick = {
                    onChange(groups + FieldbookChecklistGroup(id = "grp_${System.currentTimeMillis()}_${groups.size}"))
                },
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
            ) { Text("+ Add Group") }
        }
        groups.forEachIndexed { idx, grp ->
            CairnSunkenBox {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = grp.groupTitle,
                        onValueChange = { v -> onChange(groups.mapIndexed { i, g -> if (i == idx) g.copy(groupTitle = v) else g }) },
                        label = { Text("Group heading") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { onChange(groups.filterIndexed { i, _ -> i != idx }) }, modifier = Modifier.size(48.dp)) {
                        Icon(CairnIcons.Trash2, contentDescription = "Remove checklist group", tint = style.danger)
                    }
                }
                StructuredStringListEditor(
                    header = "ITEMS IN GROUP",
                    items = grp.items,
                    placeholder = "Add item"
                ) { nextItems ->
                    onChange(groups.mapIndexed { i, g -> if (i == idx) g.copy(items = nextItems) else g })
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StructuredProjectPhasesEditor(
    phases: List<FieldbookProjectPhase>,
    candidateSubGuides: List<FieldbookGuide>,
    onChange: (List<FieldbookProjectPhase>) -> Unit
) {
    val style = LocalSanctuaryStyle.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Project Phases", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = style.emberText)
            CairnSecondaryButton(
                onClick = {
                    onChange(phases + FieldbookProjectPhase(id = "ph_${System.currentTimeMillis()}_${phases.size}"))
                },
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
            ) { Text("+ Add Phase") }
        }
        phases.forEachIndexed { idx, ph ->
            CairnSunkenBox {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("PHASE ${idx + 1}", style = MaterialTheme.typography.labelSmall, fontFamily = CairnMonoFamily, color = style.emberText)
                    IconButton(onClick = { onChange(phases.filterIndexed { i, _ -> i != idx }) }, modifier = Modifier.size(48.dp)) {
                        Icon(CairnIcons.Trash2, contentDescription = "Remove phase", tint = style.danger)
                    }
                }
                OutlinedTextField(
                    value = ph.title,
                    onValueChange = { v -> onChange(phases.mapIndexed { i, p -> if (i == idx) p.copy(title = v) else p }) },
                    label = { Text("Phase title") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = ph.dependencyNote,
                    onValueChange = { v -> onChange(phases.mapIndexed { i, p -> if (i == idx) p.copy(dependencyNote = v) else p }) },
                    label = { Text("Depends on (optional)") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = ph.checkpoint,
                    onValueChange = { v -> onChange(phases.mapIndexed { i, p -> if (i == idx) p.copy(checkpoint = v) else p }) },
                    label = { Text("Checkpoint sign (optional)") },
                    modifier = Modifier.fillMaxWidth()
                )
                if (candidateSubGuides.isNotEmpty()) {
                    Text("REUSE GUIDES IN THIS PHASE", style = MaterialTheme.typography.labelSmall, color = style.text2)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        candidateSubGuides.take(8).forEach { cand ->
                            val on = cand.id in ph.linkedGuideIds
                            CairnSelectChip(
                                label = cand.title,
                                selected = on,
                                onClick = {
                                    val next = if (on) ph.linkedGuideIds - cand.id else ph.linkedGuideIds + cand.id
                                    onChange(phases.mapIndexed { i, p -> if (i == idx) p.copy(linkedGuideIds = next) else p })
                                },
                                isEmberHighlight = true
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
fun FieldbookUseAndReflectDialog(
    guideTitle: String,
    onSaveLogOnly: (outcome: String, worked: String, changeNext: String, noticed: String) -> Unit,
    onSaveAndOpenJournal: (outcome: String, worked: String, changeNext: String, noticed: String) -> Unit,
    onDismiss: () -> Unit
) {
    val style = LocalSanctuaryStyle.current
    var outcome by rememberSaveable { mutableStateOf("worked_for_me") }
    var whatWorked by rememberSaveable { mutableStateOf("") }
    var whatToChange by rememberSaveable { mutableStateOf("") }
    var whatNoticed by rememberSaveable { mutableStateOf("") }

    FieldbookModalShell(onDismiss = onDismiss) {
        Text(
            "How did '$guideTitle' go?",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            color = style.text,
            modifier = Modifier.semantics { heading() }
        )
        Text(
            "Record honest evidence from real life — what actually helped or needs tweaking.",
            style = MaterialTheme.typography.bodySmall,
            color = style.text2
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(
                "worked_for_me" to "Worked for me",
                "tried_it" to "Tried it",
                "changed_it" to "Changed it",
                "paused" to "Paused"
            ).forEach { (id, lbl) ->
                CairnSelectChip(label = lbl, selected = outcome == id, onClick = { outcome = id }, isEmberHighlight = true)
            }
        }
        OutlinedTextField(value = whatWorked, onValueChange = { whatWorked = it }, label = { Text("What worked? (optional)") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = whatToChange, onValueChange = { whatToChange = it }, label = { Text("What would you change next time? (optional)") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = whatNoticed, onValueChange = { whatNoticed = it }, label = { Text("What did you notice? (optional)") }, modifier = Modifier.fillMaxWidth())

        CairnPrimaryButton(
            onClick = {
                onSaveLogOnly(outcome, whatWorked, whatToChange, whatNoticed)
                onDismiss()
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Log Use Evidence") }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            CairnSecondaryButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Skip") }
            CairnSecondaryButton(
                onClick = {
                    onSaveAndOpenJournal(outcome, whatWorked, whatToChange, whatNoticed)
                    onDismiss()
                },
                modifier = Modifier.weight(1f)
            ) { Text("Save + Reflect") }
        }
    }
}

@Composable
fun FieldbookDeleteConfirmDialog(
    impact: FieldbookDeleteImpact,
    onConfirmDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    val style = LocalSanctuaryStyle.current
    FieldbookModalShell(onDismiss = onDismiss, borderColor = style.danger) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(CairnIcons.AlertTriangle, contentDescription = null, tint = style.danger, modifier = Modifier.size(20.dp))
            Text(
                "Delete '${impact.guideTitle}'?",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = style.text,
                modifier = Modifier.semantics { heading() }
            )
        }
        Text(
            "You'll have a moment to undo right after deleting. Here is everything that will be safely unlinked:",
            style = MaterialTheme.typography.bodySmall,
            color = style.text2
        )

        CairnSunkenBox(borderColor = style.danger.copy(alpha = 0.45f)) {
            if (impact.referencedByGuideTitles.isNotEmpty()) {
                Text("• Referenced by guides: ${impact.referencedByGuideTitles.joinToString(", ")}", style = MaterialTheme.typography.bodySmall, color = style.text)
            }
            if (impact.linkedTimeBlockCount > 0) {
                Text("• ${impact.linkedTimeBlockCount} Time Block(s) will become standalone blocks", style = MaterialTheme.typography.bodySmall, color = style.text)
            }
            if (impact.hasActiveReminder) {
                Text("• Its 'Keep fresh' reminder schedule will be removed", style = MaterialTheme.typography.bodySmall, color = style.text)
            }
            if (impact.useLogCount > 0) {
                Text("• ${impact.useLogCount} real-use log(s) will be cleared", style = MaterialTheme.typography.bodySmall, color = style.text)
            }
            if (impact.linkedJournalCount > 0) {
                Text("• ${impact.linkedJournalCount} Reflect journal note(s) will keep their text with an unlinked snapshot", style = MaterialTheme.typography.bodySmall, color = style.text)
            }
            if (impact.referencedByGuideTitles.isEmpty() && impact.linkedTimeBlockCount == 0 && !impact.hasActiveReminder && impact.useLogCount == 0 && impact.linkedJournalCount == 0) {
                Text("• No other guides, blocks, or active reminders link to this guide.", style = MaterialTheme.typography.bodySmall, color = style.text2)
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            CairnSecondaryButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Keep Guide") }
            CairnPrimaryButton(
                onClick = {
                    onConfirmDelete()
                    onDismiss()
                },
                containerColor = style.danger,
                contentColor = style.onEmber,
                modifier = Modifier.weight(1f)
            ) { Text("Delete Guide") }
        }
    }
}

@Composable
fun FieldbookCollectionDialog(
    onSave: (name: String, description: String) -> Unit,
    onDismiss: () -> Unit
) {
    val style = LocalSanctuaryStyle.current
    var name by rememberSaveable { mutableStateOf("") }
    var description by rememberSaveable { mutableStateOf("") }
    var err by remember { mutableStateOf<String?>(null) }

    FieldbookModalShell(onDismiss = onDismiss) {
        Text(
            "New Collection",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            color = style.text,
            modifier = Modifier.semantics { heading() }
        )
        OutlinedTextField(
            value = name,
            onValueChange = { name = it; err = null },
            label = { Text("Collection name") },
            isError = err != null,
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        err?.let { Text(it, color = style.danger, style = MaterialTheme.typography.labelSmall) }
        OutlinedTextField(
            value = description,
            onValueChange = { description = it },
            label = { Text("Short note (optional)") },
            modifier = Modifier.fillMaxWidth()
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            CairnSecondaryButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Cancel") }
            CairnPrimaryButton(
                onClick = {
                    if (name.isBlank()) err = "Collection name cannot be empty."
                    else {
                        onSave(name.trim(), description.trim())
                        onDismiss()
                    }
                },
                modifier = Modifier.weight(1f)
            ) { Text("Create") }
        }
    }
}

@Composable
fun FieldbookPurposeCustomizerDialog(
    purposes: List<FieldbookPurposeMeta>,
    onMove: (purposeId: String, delta: Int) -> Unit,
    onDismiss: () -> Unit
) {
    val style = LocalSanctuaryStyle.current
    FieldbookModalShell(onDismiss = onDismiss) {
        Text(
            "Customise Browse by Purpose",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            color = style.text,
            modifier = Modifier.semantics { heading() }
        )
        Text(
            "Put the kinds of practical knowledge you reach for most often at the front.",
            style = MaterialTheme.typography.bodySmall,
            color = style.text2
        )
        purposes.forEachIndexed { idx, p ->
            CairnSunkenBox {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(p.label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = style.text)
                        Text(p.shortDescription, style = MaterialTheme.typography.labelSmall, color = style.text2, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                    Row {
                        IconButton(
                            onClick = { onMove(p.id, -1) },
                            enabled = idx > 0,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(CairnIcons.ArrowUp, contentDescription = "Move ${p.label} up", tint = if (idx > 0) style.text else style.text3)
                        }
                        IconButton(
                            onClick = { onMove(p.id, 1) },
                            enabled = idx < purposes.lastIndex,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(CairnIcons.ArrowDown, contentDescription = "Move ${p.label} down", tint = if (idx < purposes.lastIndex) style.text else style.text3)
                        }
                    }
                }
            }
        }
        CairnPrimaryButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) { Text("Done") }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FieldbookCollectionPickerDialog(
    guide: FieldbookGuide,
    collections: List<FieldbookCollection>,
    onSelectCollection: (String?) -> Unit,
    onCreateCollection: (String, String) -> Unit,
    onDismiss: () -> Unit
) {
    val style = LocalSanctuaryStyle.current
    var showCreateForm by rememberSaveable { mutableStateOf(false) }
    var newName by rememberSaveable { mutableStateOf("") }
    var newDesc by rememberSaveable { mutableStateOf("") }
    var nameError by remember { mutableStateOf<String?>(null) }

    FieldbookModalShell(onDismiss = onDismiss) {
        Text(
            "Move '${guide.title}' to a collection",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            color = style.text,
            modifier = Modifier.semantics { heading() }
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            CairnSelectChip(
                label = "No folder yet",
                selected = guide.collectionId == null,
                onClick = {
                    onSelectCollection(null)
                    onDismiss()
                },
                isEmberHighlight = true
            )
            collections.forEach { col ->
                CairnSelectChip(
                    label = col.name,
                    selected = guide.collectionId == col.id,
                    onClick = {
                        onSelectCollection(col.id)
                        onDismiss()
                    },
                    isEmberHighlight = true
                )
            }
        }

        CairnSecondaryButton(
            onClick = { showCreateForm = !showCreateForm },
            isActive = showCreateForm,
            modifier = Modifier.fillMaxWidth()
        ) { Text(if (showCreateForm) "Hide new collection" else "+ New Collection") }

        if (showCreateForm) {
            OutlinedTextField(
                value = newName,
                onValueChange = { newName = it; nameError = null },
                label = { Text("Collection name") },
                isError = nameError != null,
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            nameError?.let { Text(it, color = style.danger, style = MaterialTheme.typography.labelSmall) }
            OutlinedTextField(
                value = newDesc,
                onValueChange = { newDesc = it },
                label = { Text("Short note (optional)") },
                modifier = Modifier.fillMaxWidth()
            )
            CairnPrimaryButton(
                onClick = {
                    if (newName.isBlank()) {
                        nameError = "Enter a collection name."
                    } else {
                        onCreateCollection(newName.trim(), newDesc.trim())
                        showCreateForm = false
                        newName = ""
                        newDesc = ""
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Create Collection") }
        }

        CairnSecondaryButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) { Text("Close") }
    }
}

@Composable
fun FieldbookExportDialog(
    guide: FieldbookGuide,
    allGuides: List<FieldbookGuide>,
    useLogs: List<FieldbookUseLog>,
    onDismiss: () -> Unit
) {
    val style = LocalSanctuaryStyle.current
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var includePrivatePrep by rememberSaveable(guide.id) { mutableStateOf(false) }
    var copiedFeedback by remember { mutableStateOf(false) }

    val markdown = remember(guide, allGuides, useLogs, includePrivatePrep) {
        FieldbookEngine.formatGuideMarkdownExport(
            guide = guide,
            allGuides = allGuides,
            useLogs = useLogs,
            includePrivatePrep = includePrivatePrep
        )
    }

    FieldbookModalShell(onDismiss = onDismiss) {
        Text(
            "Share or Copy Guide",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            color = style.text,
            modifier = Modifier.semantics { heading() }
        )
        Text(
            "Plain readable text — clean to paste or share anywhere offline.",
            style = MaterialTheme.typography.bodySmall,
            color = style.text2
        )

        if (guide.shape == FieldbookShapeIds.SITUATION_GUIDE && guide.situation?.privatePrepNotes?.isNotBlank() == true) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .toggleable(
                        value = includePrivatePrep,
                        role = Role.Checkbox,
                        onValueChange = { includePrivatePrep = it }
                    ),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Include private prep notes", style = MaterialTheme.typography.bodySmall, color = style.text)
                Checkbox(
                    checked = includePrivatePrep,
                    onCheckedChange = null,
                    colors = CheckboxDefaults.colors(checkedColor = style.ember, uncheckedColor = style.lineStrong)
                )
            }
        }

        CairnSunkenBox {
            Text(
                text = markdown,
                style = MaterialTheme.typography.bodySmall,
                color = style.text,
                fontFamily = CairnMonoFamily
            )
        }

        if (copiedFeedback) {
            Text("Copied clean text to clipboard.", style = MaterialTheme.typography.labelSmall, color = style.ok)
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            CairnSecondaryButton(
                onClick = {
                    clipboard.setText(AnnotatedString(markdown))
                    copiedFeedback = true
                },
                modifier = Modifier.weight(1f)
            ) {
                Icon(CairnIcons.Copy, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Copy Text")
            }
            CairnPrimaryButton(
                onClick = {
                    sharePlainTextSafely(context, guide.title, markdown)
                },
                modifier = Modifier.weight(1f)
            ) {
                Icon(CairnIcons.Share2, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Share")
            }
        }
        CairnSecondaryButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) { Text("Close") }
    }
}

private fun sharePlainTextSafely(context: Context, title: String, text: String) {
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, title)
        putExtra(Intent.EXTRA_TEXT, text)
    }
    val chooser = Intent.createChooser(sendIntent, title).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(chooser) }
}

@Composable
fun FieldbookScheduleBlockDialog(
    guide: FieldbookGuide,
    onSchedule: (dateStr: String, startTime: String, durationMinutes: Int) -> Unit,
    onDismiss: () -> Unit
) {
    val style = LocalSanctuaryStyle.current
    var dateStr by rememberSaveable { mutableStateOf(DateTimeUtils.todayStr()) }
    var startTime by rememberSaveable { mutableStateOf(DateTimeUtils.nowTimeStr()) }
    var durationStr by rememberSaveable { mutableStateOf(guide.estimatedMinutes.coerceIn(5, 180).toString()) }
    var errorText by remember { mutableStateOf<String?>(null) }

    FieldbookModalShell(onDismiss = onDismiss) {
        Text(
            "Schedule Practice or Use",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            color = style.text,
            modifier = Modifier.semantics { heading() }
        )
        Text(
            "Adds '${guide.title}' to Today & Time Blocking. Starting the block opens it step by step.",
            style = MaterialTheme.typography.bodySmall,
            color = style.text2
        )
        OutlinedTextField(
            value = dateStr,
            onValueChange = { dateStr = it; errorText = null },
            label = { Text("Date YYYY-MM-DD") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = startTime,
                onValueChange = { startTime = it; errorText = null },
                label = { Text("Start HH:mm") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = durationStr,
                onValueChange = { durationStr = it.filter(Char::isDigit).take(3); errorText = null },
                label = { Text("Minutes") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }
        errorText?.let { Text(it, color = style.danger, style = MaterialTheme.typography.labelSmall) }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            CairnSecondaryButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Cancel") }
            CairnPrimaryButton(
                onClick = {
                    val dur = durationStr.toIntOrNull()
                    if (dur == null || dur < 5) {
                        errorText = "Enter at least 5 minutes."
                    } else {
                        onSchedule(dateStr.trim(), startTime.trim(), dur)
                        onDismiss()
                    }
                },
                modifier = Modifier.weight(1f)
            ) { Text("Schedule Block") }
        }
    }
}
