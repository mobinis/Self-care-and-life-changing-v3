package com.selfcarehero.nativeapp.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.selfcarehero.nativeapp.domain.DateTimeUtils
import com.selfcarehero.nativeapp.domain.MoneyCurrencyHelper
import com.selfcarehero.nativeapp.domain.MoneyEvidenceOutcome
import com.selfcarehero.nativeapp.domain.MoneyEvidenceType
import com.selfcarehero.nativeapp.domain.MoneyOpportunityEvidence
import com.selfcarehero.nativeapp.domain.MoneyPillarEngine
import com.selfcarehero.nativeapp.domain.MoneyPillarState
import com.selfcarehero.nativeapp.domain.MoneyValidationStage
import com.selfcarehero.nativeapp.domain.MoneyVenture
import com.selfcarehero.nativeapp.ui.SanctuaryViewModel
import com.selfcarehero.nativeapp.ui.addMoneyOpportunityEvidence
import com.selfcarehero.nativeapp.ui.deleteMoneyOpportunityEvidence
import com.selfcarehero.nativeapp.ui.theme.LocalSanctuaryStyle
import com.selfcarehero.nativeapp.ui.updateMoneyOpportunityEvidence
import com.selfcarehero.nativeapp.ui.components.CairnCard
import com.selfcarehero.nativeapp.ui.components.CairnEditorialDivider
import com.selfcarehero.nativeapp.ui.components.CairnPrimaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSecondaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSelectChip
import com.selfcarehero.nativeapp.ui.components.CairnSunkenBox
import com.selfcarehero.nativeapp.ui.components.CairnTagBadge
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.semantics.Role

/**
 * Focused opportunity validation detail card for the selected venture only.
 * Separates self-rated attractiveness, legacy unverified notes, structured evidence,
 * experiments, settled ledger sales, and hypothetical pipeline estimates.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun MoneyOpportunityValidationCard(
    venture: MoneyVenture,
    money: MoneyPillarState,
    viewModel: SanctuaryViewModel
) {
    val style = LocalSanctuaryStyle.current
    val today = remember { DateTimeUtils.todayStr() }
    val validation = remember(
        venture,
        money.opportunityEvidence,
        money.transactions,
        money.leads,
        money.deliveries,
        today
    ) {
        MoneyPillarEngine.evaluateOpportunityValidation(
            venture = venture,
            allEvidence = money.opportunityEvidence,
            transactions = money.transactions,
            leads = money.leads,
            deliveries = money.deliveries,
            todayStr = today
        )
    }

    val oppEvidence = remember(money.opportunityEvidence, venture.id) {
        money.opportunityEvidence.filter { it.opportunityId == venture.id }
    }
    val issueMap = remember(validation.invalidEvidenceIssues) {
        validation.invalidEvidenceIssues.associate { it.evidenceId to it.reasons }
    }

    var formOpen by remember(venture.id) { mutableStateOf(false) }
    var editingId by remember(venture.id) { mutableStateOf<String?>(null) }
    var evType by remember(venture.id) { mutableStateOf(MoneyEvidenceType.CUSTOMER_INTERVIEW) }
    var evDate by remember(venture.id) { mutableStateOf(today) }
    var evChannel by remember(venture.id) { mutableStateOf("") }
    var evCount by remember(venture.id) { mutableStateOf("1") }
    var evOutcome by remember(venture.id) { mutableStateOf(MoneyEvidenceOutcome.POSITIVE) }
    var evNote by remember(venture.id) { mutableStateOf("") }
    var evLink by remember(venture.id) { mutableStateOf("") }
    var evIsExperiment by remember(venture.id) { mutableStateOf(false) }
    var evExpTitle by remember(venture.id) { mutableStateOf("") }
    var evExpCriteria by remember(venture.id) { mutableStateOf("") }
    var formIssues by remember(venture.id) { mutableStateOf<List<String>>(emptyList()) }

    fun resetForm() {
        editingId = null
        evType = MoneyEvidenceType.CUSTOMER_INTERVIEW
        evDate = today
        evChannel = ""
        evCount = "1"
        evOutcome = MoneyEvidenceOutcome.POSITIVE
        evNote = ""
        evLink = ""
        evIsExperiment = false
        evExpTitle = ""
        evExpCriteria = ""
        formIssues = emptyList()
        formOpen = false
    }

    fun startEdit(ev: MoneyOpportunityEvidence) {
        editingId = ev.id
        evType = ev.type
        evDate = ev.observedDateStr
        evChannel = ev.sourceChannel
        evCount = ev.observationCount.toString()
        evOutcome = ev.outcome
        evNote = ev.note
        evLink = ev.supportingLink
        evIsExperiment = ev.isExperiment
        evExpTitle = ev.experimentTitle
        evExpCriteria = ev.experimentCriteria
        formIssues = MoneyPillarEngine.validateOpportunityEvidenceRecord(ev, today)
        formOpen = true
    }

    val stageBg = when (validation.stage) {
        MoneyValidationStage.OPERATIONALLY_DEMONSTRATED -> style.okSoft
        MoneyValidationStage.VALIDATED_FOR_LIMITED_TEST, MoneyValidationStage.TESTING -> style.emberSoft
        else -> style.surfaceSunken
    }
    val stageFg = when (validation.stage) {
        MoneyValidationStage.OPERATIONALLY_DEMONSTRATED -> style.ok
        MoneyValidationStage.VALIDATED_FOR_LIMITED_TEST, MoneyValidationStage.TESTING -> style.emberText
        else -> style.text2
    }

    CairnCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    "Validation Status — ${venture.name}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text
                )
                CairnTagBadge(
                    text = "Stage: ${validation.stage.label}",
                    tint = stageFg,
                    background = stageBg,
                    border = stageFg.copy(alpha = 0.35f)
                )
            }
            CairnSelectChip(
                label = if (formOpen) "Close" else "Log Evidence",
                selected = formOpen,
                onClick = { if (formOpen) resetForm() else formOpen = true }
            )
        }

        Text(
            validation.stage.shortSummary,
            style = MaterialTheme.typography.bodySmall,
            color = style.text2
        )

        CairnSunkenBox {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    "Self-Rated Attractiveness: ${validation.selfRatedScore}/100 (${validation.selfRatedBand})",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text
                )
                val actualText = if (validation.actualRevenueByCurrency.isNotEmpty()) {
                    validation.actualRevenueByCurrency.joinToString(" · ") {
                        MoneyCurrencyHelper.formatMinor(it.amountMinor, it.currencyCode, money.privacyMasked)
                    }
                } else {
                    "None settled"
                }
                Text(
                    "Actual Recorded Sales: $actualText (${validation.summary.settledLinkedSalesCount} settled tx)",
                    style = MaterialTheme.typography.bodySmall,
                    color = style.text
                )
                val hypText = if (validation.hypotheticalRevenueByCurrency.isNotEmpty()) {
                    validation.hypotheticalRevenueByCurrency.joinToString(" · ") {
                        MoneyCurrencyHelper.formatMinor(it.amountMinor, it.currencyCode, money.privacyMasked)
                    }
                } else {
                    "None"
                }
                Text(
                    "Hypothetical / Pipeline: $hypText (expected, invoiced & leads)",
                    style = MaterialTheme.typography.labelSmall,
                    color = style.text2
                )
            }
        }

        if (validation.legacyUnverifiedNote.isNotEmpty()) {
            CairnSunkenBox {
                Text(
                    "Historical Unverified Note (does not advance stage): ${validation.legacyUnverifiedNote}",
                    style = MaterialTheme.typography.labelSmall,
                    color = style.text2
                )
            }
        }

        if (validation.invalidEvidenceIssues.isNotEmpty()) {
            CairnSunkenBox {
                Text(
                    "${validation.invalidEvidenceIssues.size} record(s) have validation issues and are excluded from stage progression.",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Medium,
                    color = style.danger
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                "Latest: ${validation.latestOutcomeSummary}",
                style = MaterialTheme.typography.bodySmall,
                color = style.text
            )
            Text(
                "Next validation action: ${validation.nextValidationAction}",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Medium,
                color = style.emberText
            )
            if (validation.missingEvidence.isNotEmpty()) {
                Text(
                    "Missing: ${validation.missingEvidence.take(2).joinToString(" ")}",
                    style = MaterialTheme.typography.labelSmall,
                    color = style.text2
                )
            }
            Text(
                validation.confidenceLimitations.firstOrNull().orEmpty(),
                style = MaterialTheme.typography.labelSmall,
                color = style.text3
            )
        }

        if (formOpen) {
            CairnEditorialDivider(modifier = Modifier.padding(vertical = 4.dp))
            Text(
                if (editingId != null) "Edit Evidence Record" else "Add Structured Evidence",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = style.text
            )
            Text(
                "Tier derived automatically. Avoid emails, phone numbers, or personal data.",
                style = MaterialTheme.typography.labelSmall,
                color = style.text3
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(MoneyEvidenceType.entries, key = { it.id }) { t ->
                    CairnSelectChip(
                        label = t.label,
                        selected = evType == t,
                        onClick = { evType = t }
                    )
                }
            }
            Text(
                "Derived tier: ${evType.strength.label} — ${evType.description}",
                style = MaterialTheme.typography.labelSmall,
                color = style.text2
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = evDate,
                    onValueChange = { evDate = it },
                    label = { Text("Date YYYY-MM-DD") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = evCount,
                    onValueChange = { evCount = it },
                    label = { Text("Count") },
                    singleLine = true,
                    modifier = Modifier.weight(0.45f)
                )
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                MoneyEvidenceOutcome.entries.forEach { o ->
                    CairnSelectChip(
                        label = o.label,
                        selected = evOutcome == o,
                        onClick = { evOutcome = o }
                    )
                }
            }
            OutlinedTextField(
                value = evChannel,
                onValueChange = { evChannel = it },
                label = { Text("Source / channel") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = evNote,
                onValueChange = { evNote = it },
                label = { Text("Observed note (no PII)") },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = evLink,
                onValueChange = { evLink = it },
                label = { Text("Optional https:// link") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .toggleable(
                        value = evIsExperiment,
                        role = Role.Checkbox,
                        onValueChange = { evIsExperiment = it }
                    ),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(checked = evIsExperiment, onCheckedChange = null)
                Text(
                    "Tracks a real-world experiment",
                    style = MaterialTheme.typography.bodySmall,
                    color = style.text
                )
            }
            if (evIsExperiment) {
                OutlinedTextField(
                    value = evExpTitle,
                    onValueChange = { evExpTitle = it },
                    label = { Text("Experiment title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = evExpCriteria,
                    onValueChange = { evExpCriteria = it },
                    label = { Text("Success / stop criteria") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (formIssues.isNotEmpty()) {
                Text(
                    "Excluded until fixed: ${formIssues.joinToString(" ")}",
                    style = MaterialTheme.typography.labelSmall,
                    color = style.danger
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CairnSecondaryButton(
                    onClick = { resetForm() },
                    modifier = Modifier.weight(1f)
                ) { Text("Cancel") }
                CairnPrimaryButton(
                    onClick = {
                        val countVal = evCount.trim().toIntOrNull() ?: 0
                        val existing = editingId?.let { id -> oppEvidence.firstOrNull { it.id == id } }
                        val record = MoneyOpportunityEvidence(
                            id = existing?.id.orEmpty(),
                            opportunityId = venture.id,
                            type = evType,
                            observedDateStr = evDate.trim(),
                            sourceChannel = evChannel.trim(),
                            observationCount = countVal,
                            outcome = evOutcome,
                            note = evNote.trim(),
                            strength = evType.strength,
                            supportingLink = evLink.trim(),
                            isExperiment = evIsExperiment,
                            experimentTitle = evExpTitle.trim(),
                            experimentCriteria = evExpCriteria.trim(),
                            linkedTransactionId = existing?.linkedTransactionId,
                            createdAtMs = existing?.createdAtMs ?: 0L,
                            updatedAtMs = existing?.updatedAtMs ?: 0L
                        )
                        val issues = if (existing != null) {
                            viewModel.updateMoneyOpportunityEvidence(record)
                        } else {
                            viewModel.addMoneyOpportunityEvidence(record)
                        }
                        formIssues = issues
                        if (issues.isEmpty()) resetForm()
                    },
                    modifier = Modifier.weight(1f)
                ) { Text(if (editingId != null) "Save Changes" else "Save Evidence") }
            }
        }

        CairnEditorialDivider(modifier = Modifier.padding(vertical = 4.dp))
        Text(
            "Recorded Evidence (${oppEvidence.size}) · ${validation.summary.validRecords} valid",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = style.text
        )
        if (oppEvidence.isEmpty()) {
            Text(
                "No structured evidence logged yet. Ratings and text notes alone remain in Hypothesis.",
                style = MaterialTheme.typography.labelSmall,
                color = style.text3
            )
        } else {
            oppEvidence.forEach { ev ->
                val reasons = issueMap[ev.id].orEmpty()
                val isInvalid = reasons.isNotEmpty()
                CairnSunkenBox {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            CairnTagBadge(
                                text = ev.type.label,
                                tint = if (isInvalid) style.danger else style.text,
                                background = if (isInvalid) style.dangerSoft else style.surface,
                                border = if (isInvalid) style.danger.copy(alpha = 0.35f) else style.line
                            )
                            CairnTagBadge(text = ev.strength.label)
                            CairnTagBadge(text = ev.outcome.label)
                            if (ev.isExperiment) {
                                CairnTagBadge(text = "Experiment", isEmber = true)
                            }
                        }
                        Text(
                            "${ev.observedDateStr.ifBlank { "no date" }} · ${ev.sourceChannel.ifBlank { "no channel" }} · count: ${ev.observationCount}",
                            style = MaterialTheme.typography.labelSmall,
                            color = style.text2
                        )
                        if (ev.experimentTitle.isNotBlank()) {
                            Text(
                                "Experiment: ${ev.experimentTitle}${if (ev.experimentCriteria.isNotBlank()) " (${ev.experimentCriteria})" else ""}",
                                style = MaterialTheme.typography.bodySmall,
                                color = style.text
                            )
                        }
                        if (ev.note.isNotBlank()) {
                            Text(
                                ev.note,
                                style = MaterialTheme.typography.bodySmall,
                                color = style.text2
                            )
                        }
                        if (isInvalid) {
                            Text(
                                "Invalid: ${reasons.joinToString(" ")}",
                                style = MaterialTheme.typography.labelSmall,
                                color = style.danger
                            )
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            CairnSelectChip(
                                label = "Edit",
                                selected = false,
                                onClick = { startEdit(ev) }
                            )
                            CairnSelectChip(
                                label = "Delete",
                                selected = false,
                                onClick = { viewModel.deleteMoneyOpportunityEvidence(ev.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}
