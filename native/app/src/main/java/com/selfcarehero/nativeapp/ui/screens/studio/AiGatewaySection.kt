package com.selfcarehero.nativeapp.ui.screens.studio

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.selfcarehero.nativeapp.domain.AiGatewayEngine
import com.selfcarehero.nativeapp.domain.AiGatewayParseResult
import com.selfcarehero.nativeapp.domain.AiGatewayProposalDiff
import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.ui.SanctuaryViewModel
import com.selfcarehero.nativeapp.ui.components.CairnCard
import com.selfcarehero.nativeapp.ui.components.CairnPrimaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSecondaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSelectChip
import com.selfcarehero.nativeapp.ui.components.CairnSunkenBox
import com.selfcarehero.nativeapp.ui.theme.CairnMonoFamily
import com.selfcarehero.nativeapp.ui.theme.LocalSanctuaryStyle

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiGatewaySection(
    appState: AppState,
    viewModel: SanctuaryViewModel
) {
    val style = LocalSanctuaryStyle.current
    val clipboard = LocalClipboardManager.current

    var taskId by rememberSaveable { mutableStateOf("GenerateRecallPrompts") }
    var promptDraft by rememberSaveable { mutableStateOf("Turn my boundary notes into one recall card.") }
    var optedInIds by remember { mutableStateOf(setOf<String>()) }
    var replyDraft by rememberSaveable { mutableStateOf("") }
    var parseError by rememberSaveable { mutableStateOf<String?>(null) }
    var stagedProposal by remember { mutableStateOf<AiGatewayProposalDiff?>(null) }

    val pool = remember(appState.jr, appState.moneyPillar) { AiGatewayEngine.sensitivePool(appState) }
    val scoped = remember(appState, taskId, promptDraft, optedInIds) {
        AiGatewayEngine.buildScopedPayload(appState, taskId, promptDraft, optedInIds)
    }
    val packaged = remember(scoped) { AiGatewayEngine.exportOfflinePrompt(scoped) }

    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            CairnCard {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Safe AI Gateway · Offline Prompt Packager",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text
                    )
                    Text(
                        text = "Air-gapped copy-paste workflow. Journal, Voice, and Money are blocked unless explicitly opted in per item.",
                        style = MaterialTheme.typography.bodySmall,
                        color = style.text2
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AiGatewayEngine.TASKS.forEach { task ->
                            CairnSelectChip(
                                label = task.label,
                                selected = task.id == taskId,
                                onClick = { taskId = task.id }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = promptDraft,
                        onValueChange = { promptDraft = it },
                        label = { Text("Task input") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2
                    )
                    if (pool.isNotEmpty()) {
                        Text(
                            text = "Sensitive Vault (Off by Default · Opt-in per item)",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = style.warn
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            pool.forEach { item ->
                                val selected = item.id in optedInIds
                                CairnSelectChip(
                                    label = item.label,
                                    selected = selected,
                                    onClick = {
                                        optedInIds = if (selected) optedInIds - item.id else optedInIds + item.id
                                    }
                                )
                            }
                        }
                    }
                    CairnSunkenBox {
                        Text(
                            text = packaged,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                            color = style.text
                        )
                    }
                    CairnPrimaryButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(packaged))
                            viewModel.showToast("Copied offline prompt (~${scoped.estimatedTokens} tokens)")
                        },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) { Text("Copy Offline Prompt Package") }
                }
            }
        }

        item {
            CairnCard {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Import Reply -> Proposal Diff",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text
                    )
                    OutlinedTextField(
                        value = replyDraft,
                        onValueChange = {
                            replyDraft = it
                            parseError = null
                        },
                        label = { Text("Paste strict JSON reply") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 3
                    )
                    parseError?.let {
                        Text(it, style = MaterialTheme.typography.labelSmall, color = style.warn)
                    }
                    CairnPrimaryButton(
                        onClick = {
                            when (val res = AiGatewayEngine.parseDraftJson(taskId, replyDraft, scoped.citations)) {
                                is AiGatewayParseResult.Invalid -> {
                                    parseError = res.error
                                }
                                is AiGatewayParseResult.Valid -> {
                                    stagedProposal = res.proposal
                                    parseError = null
                                }
                            }
                        },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) { Text("Validate & Preview Proposal Diff") }
                }
            }
        }

        stagedProposal?.let { prop ->
            item {
                CairnCard {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = prop.disclaimer,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                            color = style.warn
                        )
                        Text(prop.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = style.text)
                        Text(prop.summary, style = MaterialTheme.typography.bodySmall, color = style.text2)
                        Text(
                            text = "Sources: ${prop.citations.joinToString(", ")}",
                            style = MaterialTheme.typography.labelSmall,
                            color = style.text3
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CairnPrimaryButton(
                                onClick = {
                                    if (prop.actionKind == "create_recall_card") {
                                        viewModel.addLearnedItem(
                                            title = prop.title,
                                            takeaway = prop.summary,
                                            pillarId = "learn",
                                            category = "ai-draft",
                                            prompt = prop.recallPrompt ?: prop.title,
                                            answer = prop.recallAnswer ?: prop.summary
                                        )
                                    }
                                    stagedProposal = null
                                    viewModel.showToast("Applied AI-Generated Draft")
                                },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) { Text("Apply Draft") }
                            CairnSecondaryButton(
                                onClick = { stagedProposal = null },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) { Text("Dismiss") }
                        }
                    }
                }
            }
        }
    }
}
