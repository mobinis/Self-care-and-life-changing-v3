package com.selfcarehero.nativeapp.ui.components

import android.content.Intent
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.selfcarehero.nativeapp.domain.ActionRiskTier
import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.ManualAiContextSelection
import com.selfcarehero.nativeapp.domain.ManualAiHandoffEngine
import com.selfcarehero.nativeapp.domain.ManualAiHandoffSessionState
import com.selfcarehero.nativeapp.domain.ManualAiIntent
import com.selfcarehero.nativeapp.domain.PreparedAiHandoffBrief
import com.selfcarehero.nativeapp.ui.theme.CairnMonoFamily
import com.selfcarehero.nativeapp.ui.theme.LocalSanctuaryStyle

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ManualAiHandoffContent(
    appState: AppState,
    session: ManualAiHandoffSessionState,
    preparedBrief: PreparedAiHandoffBrief,
    parseErrors: List<String>,
    repairPrompt: String?,
    onSelectIntent: (ManualAiIntent) -> Unit,
    onUpdateGoalDraft: (String) -> Unit,
    onUpdateContextSelection: (ManualAiContextSelection) -> Unit,
    onToggleJournalEntry: (String) -> Unit,
    onAddRedactionTerm: (String) -> Unit,
    onRemoveRedactionTerm: (String) -> Unit,
    onAddShortcut: (String, String) -> Unit,
    onRecordHandoff: (PreparedAiHandoffBrief, String) -> Unit,
    onUpdateRawReply: (String) -> Unit,
    onValidateRawReply: (String?) -> Unit,
    onApproveProposal: (String) -> Unit,
    onRejectProposal: (String) -> Unit,
    onToggleLowRiskPreApproval: (String) -> Unit,
    onUndoHistoryEntry: (String) -> Unit,
    onShowToast: (String) -> Unit
) {
    val style = LocalSanctuaryStyle.current
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    var subTab by rememberSaveable { mutableStateOf("prepare") } // prepare | review | history
    var redactionInput by remember { mutableStateOf("") }
    var showBriefPreview by remember { mutableStateOf(false) }
    var showJournalPicker by remember { mutableStateOf(false) }
    var showPreApprovalPanel by remember { mutableStateOf(false) }
    var showAddShortcut by remember { mutableStateOf(false) }
    var shortcutName by remember { mutableStateOf("") }
    var shortcutUrl by remember { mutableStateOf("https://") }

    val pendingCount = session.proposals.count { it.status == "pending_approval" }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Honest manual-handoff privacy banner
        Surface(
            shape = RoundedCornerShape(style.controlCorner),
            color = style.surfaceSunken,
            border = BorderStroke(1.dp, style.line),
            tonalElevation = 0.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "No-api manual handoff · local action harness",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = style.emberText
                )
                Text(
                    text = ManualAiHandoffEngine.MANUAL_HANDOFF_DISCLOSURE,
                    style = MaterialTheme.typography.bodySmall,
                    color = style.text2
                )
            }
        }

        // 3-step workflow tabs
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(
                "prepare" to "1. Brief",
                "review" to if (pendingCount > 0) "2. Reply ($pendingCount)" else "2. Reply",
                "history" to "3. History"
            ).forEach { (id, label) ->
                val isSelected = subTab == id
                CairnSelectChip(
                    label = label,
                    selected = isSelected,
                    isEmberHighlight = true,
                    onClick = { subTab = id },
                    modifier = Modifier
                        .weight(1f)
                        .semantics {
                            role = Role.Tab
                            selected = isSelected
                        }
                )
            }
        }

        when (subTab) {
            "prepare" -> {
                Text(
                    text = "What would you like help with?",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text2,
                    modifier = Modifier.semantics { heading() }
                )
                val activeIntent = ManualAiIntent.fromId(session.selectedIntentId)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ManualAiIntent.entries.forEach { intent ->
                        CairnSelectChip(
                            label = intent.label,
                            selected = intent == activeIntent,
                            isEmberHighlight = true,
                            onClick = { onSelectIntent(intent) }
                        )
                    }
                }
                Text(
                    text = activeIntent.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = style.text2
                )

                OutlinedTextField(
                    value = session.draftGoal,
                    onValueChange = onUpdateGoalDraft,
                    label = { Text("Describe your goal, question, or plugin idea") },
                    minLines = 2,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth()
                )

                HorizontalDivider(color = style.line)

                Text(
                    text = "Optional context to include (deny by default)",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text2
                )
                val sel = session.contextSelection
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CairnSelectChip(
                        label = "Today Summary",
                        selected = sel.includeTodaySummary,
                        onClick = { onUpdateContextSelection(sel.copy(includeTodaySummary = !sel.includeTodaySummary)) }
                    )
                    CairnSelectChip(
                        label = "Goals",
                        selected = sel.includeGoals,
                        onClick = { onUpdateContextSelection(sel.copy(includeGoals = !sel.includeGoals)) }
                    )
                    CairnSelectChip(
                        label = "Time Blocks",
                        selected = sel.includeTimeBlocks,
                        onClick = { onUpdateContextSelection(sel.copy(includeTimeBlocks = !sel.includeTimeBlocks)) }
                    )
                    CairnSelectChip(
                        label = "Habits & Systems",
                        selected = sel.includeHabitsAndRoutines,
                        onClick = { onUpdateContextSelection(sel.copy(includeHabitsAndRoutines = !sel.includeHabitsAndRoutines)) }
                    )
                    CairnSelectChip(
                        label = "Learning",
                        selected = sel.includeLearning,
                        onClick = { onUpdateContextSelection(sel.copy(includeLearning = !sel.includeLearning)) }
                    )
                    CairnSelectChip(
                        label = "Reminders",
                        selected = sel.includeRemindersSummary,
                        onClick = { onUpdateContextSelection(sel.copy(includeRemindersSummary = !sel.includeRemindersSummary)) }
                    )
                    CairnSelectChip(
                        label = "Insights",
                        selected = sel.includeInsightsSummary,
                        onClick = { onUpdateContextSelection(sel.copy(includeInsightsSummary = !sel.includeInsightsSummary)) }
                    )
                    CairnSelectChip(
                        label = "Plugin Schemas",
                        selected = sel.includeInstalledPluginSchemas,
                        onClick = { onUpdateContextSelection(sel.copy(includeInstalledPluginSchemas = !sel.includeInstalledPluginSchemas)) }
                    )
                    CairnSelectChip(
                        label = "Becoming (No Journals)",
                        selected = sel.includeBecoming,
                        onClick = { onUpdateContextSelection(sel.copy(includeBecoming = !sel.includeBecoming)) }
                    )
                }

                // Explicit private journal opt-in picker (excluded by default)
                CairnSecondaryButton(
                    onClick = { showJournalPicker = !showJournalPicker },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Text(
                        if (sel.selectedJournalEntryIds.isEmpty()) {
                            "Private Journals: Excluded (Tap to select specific entry)"
                        } else {
                            "Selected ${sel.selectedJournalEntryIds.size} specific journal entry(ies)"
                        }
                    )
                }
                if (showJournalPicker) {
                    CairnSunkenBox(contentPadding = PaddingValues(10.dp)) {
                        Text(
                            text = "Private journal entries are never included unless you explicitly pick an entry below (max 3).",
                            style = MaterialTheme.typography.bodySmall,
                            color = style.text2
                        )
                        val recentEntries = appState.jr.takeLast(6).reversed()
                        if (recentEntries.isEmpty()) {
                            Text("No journal entries available.", style = MaterialTheme.typography.bodySmall, color = style.text2)
                        } else {
                            recentEntries.forEach { entry ->
                                val chosen = entry.id in sel.selectedJournalEntryIds
                                CairnSelectChip(
                                    label = "${entry.d}: ${entry.t.take(36).ifBlank { "(empty)" }}",
                                    selected = chosen,
                                    isEmberHighlight = true,
                                    onClick = { onToggleJournalEntry(entry.id) }
                                )
                            }
                        }
                    }
                }

                // Custom redactions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = redactionInput,
                        onValueChange = { redactionInput = it },
                        label = { Text("Redact word or name") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    CairnSecondaryButton(
                        onClick = {
                            if (redactionInput.trim().length >= 2) {
                                onAddRedactionTerm(redactionInput)
                                redactionInput = ""
                            }
                        },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) { Text("Hide") }
                }
                if (sel.customRedactions.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        sel.customRedactions.forEach { term ->
                            CairnSelectChip(
                                label = "Hidden: $term ×",
                                selected = true,
                                onClick = { onRemoveRedactionTerm(term) }
                            )
                        }
                    }
                }

                // Always-excluded transparency + exact preview toggle
                CairnSunkenBox(contentPadding = PaddingValues(10.dp)) {
                    Text(
                        text = "Prepared brief: ${preparedBrief.includedSections.size} section(s) · ${preparedBrief.byteSize} bytes · ${preparedBrief.totalRedactedCount} redaction(s)",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text
                    )
                    Text(
                        text = "Always blocked: PIN hashes, encrypted vault keys, passwords/API keys, phone alarm internals, and unselected journals.",
                        style = MaterialTheme.typography.bodySmall,
                        color = style.text2
                    )
                    CairnSecondaryButton(
                        onClick = { showBriefPreview = !showBriefPreview },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Text(if (showBriefPreview) "Hide Exact Outgoing Brief" else "Inspect Exact Outgoing Brief")
                    }
                    if (showBriefPreview) {
                        Text(
                            text = preparedBrief.fullBriefText,
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = CairnMonoFamily,
                            color = style.text
                        )
                    }
                }

                // Step 2: Share / Copy / Open Consumer AI
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CairnPrimaryButton(
                        onClick = {
                            onRecordHandoff(preparedBrief, "Android Share Sheet")
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "Cairn Co-Pilot Brief (${activeIntent.label})")
                                putExtra(Intent.EXTRA_TEXT, preparedBrief.fullBriefText)
                            }
                            runCatching {
                                context.startActivity(Intent.createChooser(shareIntent, "Share brief to your AI app"))
                            }.onFailure {
                                clipboard.setText(AnnotatedString(preparedBrief.fullBriefText))
                                onShowToast("Copied brief to clipboard")
                            }
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Icon(CairnIcons.Share2, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Share to AI App")
                    }
                    CairnSecondaryButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(preparedBrief.fullBriefText))
                            onRecordHandoff(preparedBrief, "Copied to Clipboard")
                            onShowToast("Brief copied — paste into your AI service, then return to Step 2")
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Icon(CairnIcons.Copy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Copy Brief")
                    }
                }

                Text(
                    text = "Open in consumer AI website (copies brief first)",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text2
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    session.shortcuts.forEach { shortcut ->
                        CairnSelectChip(
                            label = shortcut.name,
                            selected = false,
                            onClick = {
                                clipboard.setText(AnnotatedString(preparedBrief.fullBriefText))
                                onRecordHandoff(preparedBrief, shortcut.name)
                                if (ManualAiHandoffEngine.isSafeExternalWebUrl(shortcut.url)) {
                                    val opened = com.selfcarehero.nativeapp.domain.SafeExternalLinkPolicy.openSafeHttpUrl(context, shortcut.url)
                                    if (opened) {
                                        onShowToast("Copied brief & opened ${shortcut.name}")
                                    } else {
                                        onShowToast("Copied brief. Open ${shortcut.name} in your browser.")
                                    }
                                } else {
                                    onShowToast("Copied brief. Blocked unsafe shortcut link for ${shortcut.name}.")
                                }
                            }
                        )
                    }
                    CairnSelectChip(
                        label = "+ Add AI Site",
                        selected = showAddShortcut,
                        isEmberHighlight = true,
                        onClick = { showAddShortcut = !showAddShortcut }
                    )
                }
                if (showAddShortcut) {
                    CairnSunkenBox(contentPadding = PaddingValues(10.dp)) {
                        OutlinedTextField(
                            value = shortcutName,
                            onValueChange = { shortcutName = it },
                            label = { Text("Service name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = shortcutUrl,
                            onValueChange = { shortcutUrl = it },
                            label = { Text("https:// URL") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        CairnPrimaryButton(
                            onClick = {
                                onAddShortcut(shortcutName, shortcutUrl)
                                shortcutName = ""
                                shortcutUrl = "https://"
                                showAddShortcut = false
                            },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) { Text("Save Shortcut") }
                    }
                }
            }

            "review" -> {
                Text(
                    text = "Paste AI response for local validation",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text2,
                    modifier = Modifier.semantics { heading() }
                )
                OutlinedTextField(
                    value = session.pendingRawReply,
                    onValueChange = onUpdateRawReply,
                    label = { Text("Paste the reply from your AI service here") },
                    minLines = 3,
                    maxLines = 7,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CairnSecondaryButton(
                        onClick = {
                            val clip = clipboard.getText()?.text.orEmpty()
                            if (clip.isBlank()) {
                                onShowToast("Clipboard is empty")
                            } else {
                                onUpdateRawReply(clip)
                                onValidateRawReply(clip)
                            }
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) { Text("Paste & Validate") }
                    CairnPrimaryButton(
                        onClick = { onValidateRawReply(null) },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) { Text("Validate Plan") }
                }

                if (parseErrors.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(style.controlCorner),
                        color = style.dangerSoft,
                        border = BorderStroke(1.dp, style.danger),
                        tonalElevation = 0.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Could not accept AI reply (nothing in Cairn was changed)",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = style.danger
                            )
                            parseErrors.forEach { err ->
                                Text("• $err", style = MaterialTheme.typography.bodySmall, color = style.text)
                            }
                            if (!repairPrompt.isNullOrBlank()) {
                                CairnSecondaryButton(
                                    onClick = {
                                        clipboard.setText(AnnotatedString(repairPrompt))
                                        onShowToast("Copied repair prompt — paste back to your AI service")
                                    },
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                ) { Text("Copy Repair Prompt for AI") }
                            }
                        }
                    }
                }

                // Optional Low-Risk Pre-Approval Rules
                CairnSecondaryButton(
                    onClick = { showPreApprovalPanel = !showPreApprovalPanel },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Text(
                        "Low-Risk Pre-Approval Rules (${session.preApprovalPolicy.preApprovedLowRiskActionTypes.size} active)"
                    )
                }
                if (showPreApprovalPanel) {
                    CairnSunkenBox(contentPadding = PaddingValues(10.dp)) {
                        Text(
                            text = "Optional: pre-approve selected low-risk additions so they apply automatically on paste (with Undo). Consequential & sensitive changes ALWAYS require direct approval.",
                            style = MaterialTheme.typography.bodySmall,
                            color = style.text2
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ManualAiHandoffEngine.CAPABILITY_REGISTRY
                                .filter { ActionRiskTier.fromId(it.riskTier).allowPreApproval }
                                .forEach { spec ->
                                    val enabled = spec.type in session.preApprovalPolicy.preApprovedLowRiskActionTypes
                                    CairnSelectChip(
                                        label = spec.label,
                                        selected = enabled,
                                        isEmberHighlight = true,
                                        onClick = { onToggleLowRiskPreApproval(spec.type) }
                                    )
                                }
                        }
                    }
                }

                HorizontalDivider(color = style.line)

                Text(
                    text = "PROPOSED CHANGES (${session.proposals.size})",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text2
                )
                if (session.proposals.isEmpty()) {
                    Text(
                        text = "No validated proposals yet. Copy your brief in Step 1, ask any consumer AI service, then paste its reply above.",
                        style = MaterialTheme.typography.bodySmall,
                        color = style.text2
                    )
                } else {
                    session.proposals.take(12).forEach { prop ->
                        val riskTier = ActionRiskTier.fromId(prop.riskTier)
                        val riskColor = when (riskTier) {
                            ActionRiskTier.LOW_RISK -> style.ok
                            ActionRiskTier.CONSEQUENTIAL -> style.warn
                            ActionRiskTier.SENSITIVE -> style.danger
                        }
                        Surface(
                            shape = RoundedCornerShape(style.controlCorner),
                            color = style.surfaceSunken,
                            border = BorderStroke(1.dp, if (prop.status == "pending_approval") riskColor else style.line),
                            tonalElevation = 0.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = prop.title,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = style.text,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = "${riskTier.label.uppercase()} · ${prop.status.replace('_', ' ').uppercase()}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = CairnMonoFamily,
                                        color = riskColor
                                    )
                                }
                                Text(prop.summary, style = MaterialTheme.typography.bodySmall, color = style.text)
                                if (prop.rationale.isNotBlank()) {
                                    Text("Why: ${prop.rationale}", style = MaterialTheme.typography.labelSmall, color = style.text2)
                                }
                                if (!prop.resultMessage.isNullOrBlank()) {
                                    Text(prop.resultMessage, style = MaterialTheme.typography.labelSmall, color = style.text2)
                                }
                                if (prop.status == "pending_approval") {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        CairnPrimaryButton(
                                            onClick = { onApproveProposal(prop.id) },
                                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                        ) {
                                            Text(if (prop.actionType == "propose_plugin_workspace") "Open in Studio" else "Approve")
                                        }
                                        CairnSecondaryButton(
                                            onClick = { onRejectProposal(prop.id) },
                                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                        ) { Text("Decline") }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            "history" -> {
                Text(
                    text = "ACTION HISTORY & UNDO (${session.actionHistory.size})",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text2,
                    modifier = Modifier.semantics { heading() }
                )
                if (session.actionHistory.isEmpty()) {
                    Text(
                        text = "Approved, declined, failed, and undone AI actions will be recorded here.",
                        style = MaterialTheme.typography.bodySmall,
                        color = style.text2
                    )
                } else {
                    session.actionHistory.take(15).forEach { entry ->
                        Surface(
                            shape = RoundedCornerShape(style.controlCorner),
                            color = style.surfaceSunken,
                            border = BorderStroke(1.dp, style.line),
                            tonalElevation = 0.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = entry.title,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = style.text,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = entry.outcome.replace('_', ' ').uppercase(),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = CairnMonoFamily,
                                        color = when (entry.outcome) {
                                            "applied", "auto_applied" -> style.ok
                                            "failed" -> style.danger
                                            else -> style.text2
                                        }
                                    )
                                }
                                Text(entry.detail, style = MaterialTheme.typography.bodySmall, color = style.text2)
                                if (entry.reversible && entry.undoneAtMs == null && entry.outcome in setOf("applied", "auto_applied")) {
                                    CairnSecondaryButton(
                                        onClick = { onUndoHistoryEntry(entry.id) },
                                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                    ) { Text("Undo This Change") }
                                }
                            }
                        }
                    }
                }

                if (session.savedInsightNotes.isNotEmpty()) {
                    HorizontalDivider(color = style.line)
                    Text("Saved pattern insight notes", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = style.text2)
                    session.savedInsightNotes.take(6).forEach { note ->
                        CairnSunkenBox(contentPadding = PaddingValues(10.dp)) {
                            Text(note.title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = style.text)
                            Text(note.body, style = MaterialTheme.typography.bodySmall, color = style.text2)
                        }
                    }
                }

                if (session.threadEntries.isNotEmpty()) {
                    HorizontalDivider(color = style.line)
                    Text("Saved handoff & migrated history", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = style.text2)
                    session.threadEntries.takeLast(8).reversed().forEach { msg ->
                        CairnSunkenBox(contentPadding = PaddingValues(8.dp)) {
                            Text(
                                text = "${msg.role.replace('_', ' ').uppercase()}${if (msg.migratedFromLegacy) " · PRESERVED" else ""}",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = CairnMonoFamily,
                                color = style.emberText
                            )
                            Text(msg.text.take(280), style = MaterialTheme.typography.bodySmall, color = style.text)
                        }
                    }
                }
            }
        }
    }
}
