package com.selfcarehero.nativeapp.ui.screens.studio

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalClipboardManager
import com.selfcarehero.nativeapp.domain.AiGatewayEngine
import com.selfcarehero.nativeapp.domain.AiGatewayParseResult
import com.selfcarehero.nativeapp.domain.AiGatewayProposalDiff
import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.ui.SanctuaryViewModel
import com.selfcarehero.nativeapp.ui.approveAiGatewayProposal
import com.selfcarehero.nativeapp.ui.cancelAiGatewayRequest
import com.selfcarehero.nativeapp.ui.deleteAiGatewayCredential
import com.selfcarehero.nativeapp.ui.rejectAiGatewayProposal
import com.selfcarehero.nativeapp.ui.requestAiGatewayAssistance
import com.selfcarehero.nativeapp.ui.setAiGatewayCredential
import com.selfcarehero.nativeapp.ui.setAiGatewayEnabled
import com.selfcarehero.nativeapp.ui.setAiGatewayOfflineFallback
import com.selfcarehero.nativeapp.ui.setAiGatewayProvider
import com.selfcarehero.nativeapp.ui.setAiGatewayRecordConsent
import com.selfcarehero.nativeapp.ui.setAiGatewayScopePermission
import com.selfcarehero.nativeapp.ui.setAiGatewayTaskPermission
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
    val config by viewModel.aiGatewayConfig.collectAsState()
    val busy by viewModel.aiGatewayBusy.collectAsState()
    val error by viewModel.aiGatewayError.collectAsState()
    val offlinePrompt by viewModel.aiGatewayOfflinePrompt.collectAsState()
    val proposal by viewModel.aiGatewayProposal.collectAsState()

    var taskId by rememberSaveable { mutableStateOf("TutorExplanation") }
    var prompt by rememberSaveable { mutableStateOf("") }
    var selectedContextIds by rememberSaveable(taskId) { mutableStateOf(emptySet<String>()) }
    var keyDraft by rememberSaveable { mutableStateOf("") }
    var modelDraft by remember(config.providerId, config.modelId) { mutableStateOf(config.modelId) }
    var baseUrlDraft by remember(config.providerId, config.baseUrl) { mutableStateOf(config.baseUrl) }
    var replyDraft by rememberSaveable { mutableStateOf("") }
    var localProposal by remember { mutableStateOf<AiGatewayProposalDiff?>(null) }
    var parseError by rememberSaveable { mutableStateOf<String?>(null) }

    val activeProposal = localProposal ?: proposal
    val selectedTask = AiGatewayEngine.taskById(taskId) ?: AiGatewayEngine.TASKS.firstOrNull()
        ?: return
    val pool = remember(appState, taskId) { AiGatewayEngine.contextPool(appState) }
    val visibleItems = pool.filter { it.scope in selectedTask.allowedScopes }
    val payload = remember(appState, config, taskId, prompt) {
        AiGatewayEngine.buildScopedPayload(appState, config, taskId, prompt, selectedContextIds)
    }
    val provider = AiGatewayEngine.providerById(config.providerId) ?: AiGatewayEngine.PROVIDERS.firstOrNull()
        ?: return

    Column(
        modifier = Modifier
            .fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        CairnCard {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Optional AI Gateway · User-controlled",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text
                )
                Text(
                    "Cairn works without AI, a network connection, or an API key. Requests contain only the task input and context explicitly allowed below. AI drafts never change the app until you review and approve them.",
                    style = MaterialTheme.typography.bodySmall,
                    color = style.text2
                )
                RowSetting("Enable AI requests", config.enabled) { viewModel.setAiGatewayEnabled(it) }
                Text("Provider", style = MaterialTheme.typography.labelMedium, color = style.text)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    AiGatewayEngine.PROVIDERS.forEach { option ->
                        CairnSelectChip(
                            label = option.label,
                            selected = config.providerId == option.id,
                            onClick = {
                                viewModel.setAiGatewayProvider(option.id, option.defaultModelId, if (option.id == config.providerId) config.baseUrl else "")
                                modelDraft = option.defaultModelId
                                baseUrlDraft = if (option.id == config.providerId) config.baseUrl else ""
                            }
                        )
                    }
                }
                if (provider.models.size > 1 || provider.allowsCustomModelId) {
                    OutlinedTextField(
                        value = modelDraft,
                        onValueChange = { modelDraft = it.take(128) },
                        label = { Text("Model ID") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    Text("Model: ${provider.models.firstOrNull { it.id == config.modelId }?.label ?: config.modelId}", style = MaterialTheme.typography.bodySmall, color = style.text2)
                }
                OutlinedTextField(
                    value = baseUrlDraft,
                    onValueChange = { baseUrlDraft = it.take(AiGatewayEngine.MAX_BASE_URL_CHARS) },
                    label = { Text("Provider base URL (optional override)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                CairnSecondaryButton(
                    onClick = { viewModel.setAiGatewayProvider(config.providerId, modelDraft, baseUrlDraft) },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Save provider & model") }
                OutlinedTextField(
                    value = keyDraft,
                    onValueChange = { keyDraft = it.take(AiGatewayEngine.MAX_CREDENTIAL_CHARS) },
                    label = { Text(if (config.credentialConfigured) "Replace API key (stored encrypted)" else "Provider API key (stored encrypted)") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth()
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CairnPrimaryButton(
                        onClick = {
                            viewModel.setAiGatewayCredential(keyDraft)
                            keyDraft = ""
                        },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) { Text("Save Key") }
                    CairnSecondaryButton(
                        onClick = {
                            viewModel.deleteAiGatewayCredential()
                            keyDraft = ""
                        },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) { Text("Delete Key") }
                }
                RowSetting("Offer offline prompt when unavailable", config.offlineFallbackEnabled) {
                    viewModel.setAiGatewayOfflineFallback(it)
                }
                Text(
                    if (config.credentialConfigured) "Credential configured · value is never displayed or logged." else "No key configured · gateway remains offline.",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                    color = style.text3
                )
            }
        }

        CairnCard {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Task permissions", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = style.text)
                AiGatewayEngine.TASKS.forEach { task ->
                    RowSetting(task.label, task.id in config.allowedTaskIds) {
                        viewModel.setAiGatewayTaskPermission(task.id, it)
                    }
                }
            }
        }

        CairnCard {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Data permissions · Off by default", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = style.text)
                AiGatewayEngine.SCOPES.forEach { scope ->
                    val granted = scope.id in config.grantedScopes && !scope.alwaysBlocked
                    RowSetting(
                        label = if (scope.alwaysBlocked) "${scope.label} · always blocked" else scope.label,
                        checked = granted,
                        enabled = !scope.alwaysBlocked
                    ) { viewModel.setAiGatewayScopePermission(scope.id, it) }
                }
                Text(
                    "Journal records also require individual record-level consent. Finance, private People, and recordings are excluded unless you explicitly grant each corresponding scope. Security secrets cannot be shared.",
                    style = MaterialTheme.typography.bodySmall,
                    color = style.text2
                )
                if (config.grantedScopes.contains("journal")) {
                    val journalItems = pool.filter { it.scope == "journal" }
                    if (journalItems.isEmpty()) Text("No journal records available to consent to.", style = MaterialTheme.typography.labelSmall, color = style.text3)
                    journalItems.forEach { item ->
                        RowSetting(
                            label = "Share ${item.label} for reflection assistance",
                            checked = item.id in config.recordConsents,
                            enabled = true
                        ) { viewModel.setAiGatewayRecordConsent(item.id, it) }
                    }
                }
            }
        }

        CairnCard {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Prepare a bounded task", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = style.text)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    AiGatewayEngine.TASKS.forEach { task ->
                        CairnSelectChip(label = task.label, selected = taskId == task.id, onClick = { taskId = task.id })
                    }
                }
                OutlinedTextField(
                    value = prompt,
                    onValueChange = { prompt = it.take(AiGatewayEngine.MAX_USER_PROMPT_CHARS) },
                    label = { Text("Task input · no automatic whole-app context") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3
                )
                if (visibleItems.isNotEmpty()) {
                    Text("Saved content is not included automatically. Select each item for this request; journal records also require record-level consent.", style = MaterialTheme.typography.labelSmall, color = style.text3)
                    visibleItems.take(AiGatewayEngine.MAX_CONTEXT_ITEMS).forEach { item ->
                        val scopeGranted = item.scope in config.grantedScopes
                        val recordConsentMissing = item.scope == "journal" && item.id !in config.recordConsents
                        RowSetting(
                            label = "Include ${item.label}${if (!scopeGranted) " · scope not granted" else if (recordConsentMissing) " · consent required" else ""}",
                            checked = item.id in selectedContextIds,
                            enabled = scopeGranted && !recordConsentMissing
                        ) { checked ->
                            selectedContextIds = if (checked) selectedContextIds + item.id else selectedContextIds - item.id
                        }
                    }
                }
                CairnSunkenBox {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Data to be sent preview", style = MaterialTheme.typography.labelMedium, color = style.text)
                        Text(payload.dataToBeSentPreview, style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily), color = style.text2)
                        Text("Estimated ~${payload.estimatedTokens} tokens · excluded: ${payload.excludedCategories.joinToString()}", style = MaterialTheme.typography.labelSmall, color = style.text3)
                        payload.blockedNotice?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = style.warn) }
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CairnPrimaryButton(
                        onClick = { viewModel.requestAiGatewayAssistance(taskId, prompt, selectedContextIds = selectedContextIds) },
                        enabled = !busy && taskId in config.allowedTaskIds && prompt.isNotBlank(),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) { Text(if (busy) "Sending…" else "Send approved task") }
                    if (busy) CairnSecondaryButton(onClick = { viewModel.cancelAiGatewayRequest() }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Cancel") }
                    CairnSecondaryButton(
                        onClick = {
                            val offline = AiGatewayEngine.offlinePrompt(appState, config, taskId, prompt, selectedContextIds)
                            clipboard.setText(AnnotatedString(offline))
                            viewModel.showToast("Offline prompt copied")
                        },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) { Text("Copy offline prompt") }
                }
                error?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = style.warn) }
                offlinePrompt?.let { text ->
                    CairnSunkenBox {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Offline fallback · nothing was sent", style = MaterialTheme.typography.labelMedium, color = style.warn)
                            Text(text, style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily), color = style.text2)
                            CairnSecondaryButton(onClick = { clipboard.setText(AnnotatedString(text)) }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Copy offline package") }
                        }
                    }
                }
            }
        }

        activeProposal?.let { draft ->
            CairnCard {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(draft.provenance, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = style.warn)
                    Text(draft.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = style.text)
                    Text(draft.summary, style = MaterialTheme.typography.bodySmall, color = style.text2)
                    Text(draft.uncertaintyLabel, style = MaterialTheme.typography.labelSmall, color = style.warn)
                    Text(draft.disclaimer, style = MaterialTheme.typography.labelSmall, color = style.text3)
                    if (draft.modelSuggestedSources.isNotEmpty()) {
                        Text("Unverified external links (check each source):", style = MaterialTheme.typography.labelSmall, color = style.text2)
                        draft.modelSuggestedSources.forEach { Text(it, style = MaterialTheme.typography.bodySmall, color = style.text) }
                    }
                    Text("Local citations: ${draft.citations.filterNot { it.startsWith("Unverified external link:") }.joinToString()}", style = MaterialTheme.typography.labelSmall, color = style.text3)
                    CairnSunkenBox { Text(draft.diffPreview, style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily), color = style.text) }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (draft.actionKind in AiGatewayEngine.APPLICABLE_ACTION_KINDS) {
                            CairnPrimaryButton(
                                onClick = {
                                    if (localProposal != null) {
                                        viewModel.showToast("This pasted draft is for review only; run the task through the gateway to apply a supported action.")
                                    } else {
                                        viewModel.approveAiGatewayProposal(draft.id)
                                    }
                                },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) { Text("Approve & apply") }
                        }
                        CairnSecondaryButton(
                            onClick = {
                                if (localProposal != null) localProposal = null else viewModel.rejectAiGatewayProposal(draft.id)
                            },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) { Text("Dismiss") }
                    }
                }
            }
        }

        CairnCard {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Air-gapped reply review", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = style.text)
                OutlinedTextField(value = replyDraft, onValueChange = { replyDraft = it; parseError = null }, label = { Text("Paste strict JSON draft") }, modifier = Modifier.fillMaxWidth(), minLines = 3)
                parseError?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = style.warn) }
                CairnPrimaryButton(
                    onClick = {
                        when (val parsed = AiGatewayEngine.parseDraftJson(taskId, replyDraft, payload.citations)) {
                            is AiGatewayParseResult.Invalid -> parseError = parsed.error
                            is AiGatewayParseResult.Valid -> {
                                localProposal = parsed.proposal
                                parseError = null
                            }
                        }
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Validate & preview draft") }
            }
        }
    }
}

@Composable
private fun RowSetting(label: String, checked: Boolean, enabled: Boolean = true, onCheckedChange: (Boolean) -> Unit) {
    val style = LocalSanctuaryStyle.current
    androidx.compose.foundation.layout.Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
    ) {
        Text(label, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall, color = if (enabled) style.text else style.text3)
        Switch(checked = checked, onCheckedChange = onCheckedChange, enabled = enabled)
    }
}
