package com.selfcarehero.nativeapp.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.CloudAiHubEngine
import com.selfcarehero.nativeapp.domain.CloudAiHubSessionState
import com.selfcarehero.nativeapp.domain.CloudContextSharePolicy
import com.selfcarehero.nativeapp.domain.CloudProvidersCatalog
import com.selfcarehero.nativeapp.domain.CustomCloudModelEntry
import com.selfcarehero.nativeapp.domain.CustomCloudPlatformSpec
import com.selfcarehero.nativeapp.ui.theme.CairnMonoFamily
import com.selfcarehero.nativeapp.ui.theme.LocalSanctuaryStyle

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CloudAiHubDialogContent(
    appState: AppState,
    session: CloudAiHubSessionState,
    catalog: CloudProvidersCatalog,
    loadingCatalog: Boolean,
    onSetGatewayUrl: (String) -> Unit,
    onRefreshProviders: () -> Unit,
    onSwitchTarget: (providerId: String, modelId: String, modelLabel: String, cancelIfBusy: Boolean) -> Boolean,
    onUpdateContextPolicy: (CloudContextSharePolicy) -> Unit,
    onToggleSectionExclusion: (String) -> Unit,
    onAddCustomRedaction: (String) -> Unit,
    onRemoveCustomRedaction: (String) -> Unit,
    onUpdateDraftPrompt: (String) -> Unit,
    onSendPrompt: (String?) -> Unit,
    onCancelRequest: () -> Unit,
    onApproveProposal: (String) -> Unit,
    onRejectProposal: (String) -> Unit,
    onUndoLastGoalChange: () -> Unit,
    onResetThread: () -> Unit,
    onSwitchToOfflineHelper: () -> Unit,
    onAddCustomPlatform: (CustomCloudPlatformSpec) -> Unit = {},
    onRemoveCustomPlatform: (String) -> Unit = {},
    onAddCustomModel: (CustomCloudModelEntry) -> Unit = {},
    onRemoveCustomModel: (String, String) -> Unit = { _, _ -> }
) {
    val style = LocalSanctuaryStyle.current
    var gatewayInput by remember(session.gatewayBaseUrl) { mutableStateOf(session.gatewayBaseUrl) }
    var redactInput by remember { mutableStateOf("") }
    var contextExpanded by remember { mutableStateOf(false) }
    var pendingSwitch by remember { mutableStateOf<Triple<String, String, String>?>(null) }

    var registryExpanded by remember { mutableStateOf(false) }
    var registryTab by remember { mutableStateOf("model") } // "model" | "platform"
    var newModelIdInput by remember { mutableStateOf("") }
    var newModelLabelInput by remember { mutableStateOf("") }
    var newModelSupportsTools by remember { mutableStateOf(true) }
    var newPlatLabel by remember { mutableStateOf("") }
    var newPlatProtocol by remember { mutableStateOf("openai_compatible") }
    var newPlatBaseUrl by remember { mutableStateOf("") }
    var newPlatEnvVar by remember { mutableStateOf("NONE") }
    var newPlatDefaultModel by remember { mutableStateOf("") }
    var newPlatSupportsTools by remember { mutableStateOf(true) }
    var registryError by remember { mutableStateOf<String?>(null) }

    val mergedCatalog = remember(catalog, session.customPlatforms, session.customModels) {
        CloudAiHubEngine.mergeCatalogWithCustomRegistry(catalog, session.customPlatforms, session.customModels)
    }

    val activeProvider = mergedCatalog.providers.firstOrNull { it.id == session.selectedProviderId }
        ?: mergedCatalog.providers.firstOrNull()
    val activeModel = activeProvider?.models?.firstOrNull { it.id == session.selectedModelId }
        ?: activeProvider?.models?.firstOrNull()
    if (activeProvider == null || activeModel == null) {
        Text(
            text = "No AI providers or models are currently available in this catalog. Add a custom platform or reconnect your gateway.",
            style = MaterialTheme.typography.bodySmall,
            color = style.text2
        )
        return
    }
    val preflight = remember(appState, session.contextPolicy) {
        CloudAiHubEngine.buildPreflightContextDiff(appState, session.contextPolicy)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 520.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. Server Gateway Host URL (Never API keys in client!)
        CairnSunkenBox {
            Text(
                text = "Cairn Server Gateway (Credentials stay on host server)",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = style.text
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = gatewayInput,
                    onValueChange = { gatewayInput = it },
                    placeholder = { Text("https://your-cairn-host.example") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                CairnSecondaryButton(
                    onClick = {
                        onSetGatewayUrl(gatewayInput)
                        onRefreshProviders()
                    },
                    enabled = !loadingCatalog,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Text(if (loadingCatalog) "Checking..." else "Connect")
                }
            }
            Text(
                text = "Optional external AI server gateway (credentials stay on your server, never inside the app). Remote servers require HTTPS; localhost/127.0.0.1 bridges are allowed locally, and Local Helper + redaction preview work 100% offline.",
                style = MaterialTheme.typography.bodySmall,
                color = style.text2
            )
        }

        // 2. Real Provider & Model Selectors + Capabilities Strip + Custom Platform/Model Registry
        CairnSunkenBox {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "AI Platform & Model (${if (activeProvider.configured) "Ready" else "Off"})",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (activeProvider.configured) style.ok else style.warn,
                    modifier = Modifier.weight(1f)
                )
                CairnSecondaryButton(
                    onClick = {
                        registryExpanded = !registryExpanded
                        registryError = null
                    },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(if (registryExpanded) "Close" else "+ Add Platform / Model", style = MaterialTheme.typography.labelSmall)
                }
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                mergedCatalog.providers.forEach { prov ->
                    val mod = prov.models.firstOrNull()
                    if (mod != null) {
                        CairnSelectChip(
                            label = prov.label.substringBefore(" (") + if (prov.configured) " • Ready" else " • Off",
                            selected = prov.id == activeProvider.id,
                            onClick = {
                                val ok = onSwitchTarget(prov.id, mod.id, mod.label, false)
                                if (!ok) pendingSwitch = Triple(prov.id, mod.id, mod.label)
                            },
                            isEmberHighlight = true
                        )
                    }
                }
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                activeProvider.models.forEach { mod ->
                    CairnSelectChip(
                        label = mod.label,
                        selected = mod.id == activeModel.id,
                        onClick = {
                            val ok = onSwitchTarget(activeProvider.id, mod.id, mod.label, false)
                            if (!ok) pendingSwitch = Triple(activeProvider.id, mod.id, mod.label)
                        },
                        isEmberHighlight = false
                    )
                }
            }
            Text(
                text = "${activeProvider.accountLabel} · Tools: ${if (activeModel.supportsToolCalls) "Native" else "Polyglot Harness"} · Structured JSON: ${if (activeModel.supportsStructuredOutput) "Yes" else "No"} · ${activeModel.contextWindow / 1000}k ctx",
                style = MaterialTheme.typography.labelSmall,
                fontFamily = CairnMonoFamily,
                color = style.text2
            )
            if (!activeProvider.configured) {
                Text(
                    text = "${activeProvider.statusDetail} · ${CloudAiHubEngine.getPlatformAuthGuidance(activeProvider)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = style.text2
                )
            }
            if (activeProvider.isCustom || activeModel.isCustom) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (activeModel.isCustom) {
                        CairnSecondaryButton(
                            onClick = { onRemoveCustomModel(activeProvider.id, activeModel.id) },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                        ) { Text("Remove Model", style = MaterialTheme.typography.labelSmall) }
                    }
                    if (activeProvider.isCustom) {
                        CairnSecondaryButton(
                            onClick = { onRemoveCustomPlatform(activeProvider.id) },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                        ) { Text("Remove Platform", style = MaterialTheme.typography.labelSmall) }
                    }
                }
            }

            if (registryExpanded) {
                HorizontalDivider(color = style.line)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CairnSelectChip(
                        label = "Add Any Model ID",
                        selected = registryTab == "model",
                        onClick = { registryTab = "model"; registryError = null },
                        isEmberHighlight = true,
                        modifier = Modifier.weight(1f)
                    )
                    CairnSelectChip(
                        label = "Register Platform",
                        selected = registryTab == "platform",
                        onClick = { registryTab = "platform"; registryError = null },
                        isEmberHighlight = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                if (registryTab == "model") {
                    OutlinedTextField(
                        value = newModelIdInput,
                        onValueChange = { newModelIdInput = it },
                        label = { Text("Newer or older model ID on ${activeProvider.label.substringBefore(" (")}") },
                        placeholder = { Text("e.g. qwen3-32b, gpt-3.5-turbo, deepseek-r1") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = newModelLabelInput,
                        onValueChange = { newModelLabelInput = it },
                        label = { Text("Display label (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CairnSelectChip(
                            label = if (newModelSupportsTools) "Native Tool Calling: On" else "Use Polyglot Harness",
                            selected = newModelSupportsTools,
                            onClick = { newModelSupportsTools = !newModelSupportsTools },
                            isEmberHighlight = false
                        )
                        CairnPrimaryButton(
                            onClick = {
                                val cleanId = newModelIdInput.trim()
                                if (cleanId.isBlank()) {
                                    registryError = "Enter a valid model ID."
                                } else {
                                    onAddCustomModel(
                                        CustomCloudModelEntry(
                                            providerId = activeProvider.id,
                                            id = cleanId,
                                            label = newModelLabelInput.trim().ifBlank { cleanId },
                                            supportsToolCalls = newModelSupportsTools,
                                            supportsStructuredOutput = true
                                        )
                                    )
                                    newModelIdInput = ""
                                    newModelLabelInput = ""
                                    registryError = null
                                    registryExpanded = false
                                }
                            }
                        ) { Text("Add Model") }
                    }
                } else {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            Triple("Account OAuth Bridge", "http://10.0.2.2:8317/v1", "NONE" to "gemini-2.5-pro"),
                            Triple("Ollama Local (No Key)", "http://10.0.2.2:11434/v1", "NONE" to "qwen3:8b"),
                            Triple("LM Studio Local", "http://127.0.0.1:1234/v1", "NONE" to "qwen3-8b"),
                            Triple("Qwen China", "https://dashscope.aliyuncs.com/compatible-mode/v1", "QWEN_API_KEY" to "qwen-max"),
                            Triple("DeepSeek Proxy", "https://api.deepseek.com/v1", "DEEPSEEK_API_KEY" to "deepseek-chat"),
                            Triple("Fireworks AI", "https://api.fireworks.ai/inference/v1", "FIREWORKS_API_KEY" to "accounts/fireworks/models/qwen3-235b-a22b")
                        ).forEach { (presetLabel, presetUrl, pairEnvMod) ->
                            CairnSelectChip(
                                label = presetLabel,
                                selected = false,
                                onClick = {
                                    newPlatLabel = presetLabel
                                    newPlatProtocol = "openai_compatible"
                                    newPlatBaseUrl = presetUrl
                                    newPlatEnvVar = pairEnvMod.first
                                    newPlatDefaultModel = pairEnvMod.second
                                    registryError = null
                                },
                                isEmberHighlight = false
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            "openai_compatible" to "OpenAI-Compat",
                            "anthropic_messages" to "Anthropic",
                            "google_gemini" to "Gemini"
                        ).forEach { (protoId, protoLabel) ->
                            CairnSelectChip(
                                label = protoLabel,
                                selected = newPlatProtocol == protoId,
                                onClick = { newPlatProtocol = protoId },
                                isEmberHighlight = true
                            )
                        }
                    }
                    OutlinedTextField(
                        value = newPlatLabel,
                        onValueChange = { newPlatLabel = it },
                        label = { Text("Platform Display Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = newPlatBaseUrl,
                        onValueChange = { newPlatBaseUrl = it },
                        label = { Text("Endpoint Base URL (https:// or localhost)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = newPlatEnvVar,
                        onValueChange = { newPlatEnvVar = it },
                        label = { Text("Server Env Var Name ONLY (e.g. MY_AI_KEY or NONE)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = newPlatDefaultModel,
                        onValueChange = { newPlatDefaultModel = it },
                        label = { Text("Default Model ID") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CairnSelectChip(
                            label = if (newPlatSupportsTools) "Native Tools: On" else "Polyglot Harness",
                            selected = newPlatSupportsTools,
                            onClick = { newPlatSupportsTools = !newPlatSupportsTools },
                            isEmberHighlight = false
                        )
                        CairnPrimaryButton(
                            onClick = {
                                val (spec, err) = CloudAiHubEngine.buildCustomPlatformSpec(
                                    labelRaw = newPlatLabel,
                                    protocolRaw = newPlatProtocol,
                                    baseUrlRaw = newPlatBaseUrl,
                                    apiKeyEnvVarRaw = newPlatEnvVar,
                                    defaultModelIdRaw = newPlatDefaultModel,
                                    supportsToolCalls = newPlatSupportsTools
                                )
                                if (spec == null) {
                                    registryError = err ?: "Invalid custom platform settings."
                                } else {
                                    onAddCustomPlatform(spec)
                                    newPlatLabel = ""
                                    newPlatBaseUrl = ""
                                    newPlatEnvVar = "NONE"
                                    newPlatDefaultModel = ""
                                    registryError = null
                                    registryExpanded = false
                                }
                            }
                        ) { Text("Save Platform") }
                    }
                }
                registryError?.let { err ->
                    Text(err, style = MaterialTheme.typography.bodySmall, color = style.danger)
                }
            }
        }

        pendingSwitch?.let { (pId, mId, mLabel) ->
            CairnSunkenBox(borderColor = style.ember) {
                Text(
                    text = "A request is running. Cancel it cleanly before switching to $mLabel?",
                    style = MaterialTheme.typography.bodySmall,
                    color = style.text
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CairnPrimaryButton(
                        onClick = {
                            onSwitchTarget(pId, mId, mLabel, true)
                            pendingSwitch = null
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("Cancel & Switch", maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    CairnSecondaryButton(
                        onClick = { pendingSwitch = null },
                        modifier = Modifier.weight(1f)
                    ) { Text("Keep Waiting", maxLines = 1, overflow = TextOverflow.Ellipsis) }
                }
            }
        }

        // 3. Expandable Pre-flight Context & Redaction Diff Viewer
        CairnSunkenBox {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Pre-flight Context & Redaction Diff",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text
                    )
                    Text(
                        text = "${preflight.byteSize} B outgoing · ${preflight.totalRedactedCount} redacted · Journal & secrets blocked",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = CairnMonoFamily,
                        color = style.text2
                    )
                }
                CairnSecondaryButton(
                    onClick = { contextExpanded = !contextExpanded },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(if (contextExpanded) "Hide" else "Inspect")
                }
            }

            if (contextExpanded) {
                HorizontalDivider(color = style.line)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val pol = session.contextPolicy
                    CairnSelectChip(
                        label = "Today Summary",
                        selected = pol.includeTodaySummary,
                        onClick = { onUpdateContextPolicy(pol.copy(includeTodaySummary = !pol.includeTodaySummary)) },
                        isEmberHighlight = true
                    )
                    CairnSelectChip(
                        label = "Goals & Roadmap",
                        selected = pol.includeGoalsAndRoadmap,
                        onClick = { onUpdateContextPolicy(pol.copy(includeGoalsAndRoadmap = !pol.includeGoalsAndRoadmap)) },
                        isEmberHighlight = true
                    )
                    CairnSelectChip(
                        label = "Habits & Skills",
                        selected = pol.includeHabitsAndSkills,
                        onClick = { onUpdateContextPolicy(pol.copy(includeHabitsAndSkills = !pol.includeHabitsAndSkills)) },
                        isEmberHighlight = true
                    )
                    CairnSelectChip(
                        label = "Time Blocks",
                        selected = pol.includeTimeBlocks,
                        onClick = { onUpdateContextPolicy(pol.copy(includeTimeBlocks = !pol.includeTimeBlocks)) },
                        isEmberHighlight = true
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = redactInput,
                        onValueChange = { redactInput = it },
                        placeholder = { Text("Word/name to redact...") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    CairnSecondaryButton(
                        onClick = {
                            onAddCustomRedaction(redactInput)
                            redactInput = ""
                        },
                        enabled = redactInput.trim().length >= 2
                    ) { Text("Redact") }
                }

                if (session.contextPolicy.customRedactions.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        session.contextPolicy.customRedactions.forEach { term ->
                            CairnSecondaryButton(
                                onClick = { onRemoveCustomRedaction(term) },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text("× $term", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }

                preflight.entries.filterNot { it.id.startsWith("locked_") }.forEach { entry ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(entry.section, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = style.text)
                            Text("${entry.status} · ${entry.summary}", style = MaterialTheme.typography.labelSmall, color = style.text2)
                        }
                        if (entry.status == "included" || entry.status == "redacted" || entry.id in session.contextPolicy.excludedItemIds) {
                            CairnSecondaryButton(
                                onClick = { onToggleSectionExclusion(entry.id) },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    if (entry.id in session.contextPolicy.excludedItemIds) "Restore" else "Remove",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                    }
                }

                Text(
                    text = preflight.outgoingText.ifBlank { "(Minimal metadata-only prompt — zero Cairn payload attached)" },
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = CairnMonoFamily,
                    color = style.text
                )
            }
        }

        // 4. Undo Bar + Tool Proposals (Explicit Approval Required)
        if (session.undoStack.isNotEmpty()) {
            CairnSunkenBox(borderColor = style.ember.copy(alpha = 0.4f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = session.undoStack.last().label,
                        style = MaterialTheme.typography.bodySmall,
                        color = style.text,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    CairnSecondaryButton(
                        onClick = onUndoLastGoalChange,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) { Text("Undo Last AI Edit", style = MaterialTheme.typography.labelSmall) }
                }
            }
        }

        session.proposals.forEach { prop ->
            CairnSunkenBox(borderColor = style.lineStrong) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = prop.toolName.removePrefix("propose_").replace('_', ' '),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text
                    )
                    Text(
                        text = prop.status.replace('_', ' '),
                        style = MaterialTheme.typography.labelSmall,
                        color = style.text2
                    )
                }
                if (prop.validationErrors.isNotEmpty()) {
                    Text(
                        text = prop.validationErrors.joinToString(" "),
                        style = MaterialTheme.typography.bodySmall,
                        color = style.danger
                    )
                }
                prop.goalPreview?.let { g ->
                    if (g.beforeTitle != null) {
                        Text("Before: ${g.beforeTitle}", style = MaterialTheme.typography.bodySmall, color = style.text2)
                    }
                    Text("After: ${g.afterTitle} (${g.targetKind} · ${g.priority})", style = MaterialTheme.typography.bodySmall, color = style.text)
                }
                prop.reminderPreview?.let { r ->
                    Text("${r.title} — ${r.dateYmd} ${r.timeHm} (${r.timezone}) · ${r.deliveryMode}", style = MaterialTheme.typography.bodySmall, color = style.text)
                }
                prop.pluginPreview?.let { pl ->
                    Text("${pl.displayName} (${pl.pluginId} · Tier ${pl.tier})", style = MaterialTheme.typography.bodySmall, color = style.text)
                    Text("Permissions: ${pl.requestedCapabilities.joinToString(", ")}", style = MaterialTheme.typography.labelSmall, color = style.text2)
                    Text(pl.conformanceSummary, style = MaterialTheme.typography.labelSmall, color = style.text2)
                }
                prop.journalRewritePreview?.let { rw ->
                    rw.diffLines.forEach { ln ->
                        Text(
                            text = (if (ln.kind == "removed") "- " else if (ln.kind == "added") "+ " else "  ") + ln.text,
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = CairnMonoFamily,
                            color = if (ln.kind == "removed") style.danger else if (ln.kind == "added") style.emberText else style.text2
                        )
                    }
                }
                if (!prop.resultMessage.isNullOrBlank()) {
                    Text(prop.resultMessage, style = MaterialTheme.typography.labelSmall, color = style.ok)
                }
                if (prop.status == "pending_approval") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CairnPrimaryButton(
                            onClick = { onApproveProposal(prop.id) },
                            modifier = Modifier.weight(1f)
                        ) { Text("Approve & Apply", maxLines = 1, overflow = TextOverflow.Ellipsis) }
                        CairnSecondaryButton(
                            onClick = { onRejectProposal(prop.id) },
                            modifier = Modifier.weight(0.8f)
                        ) { Text("Reject", maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    }
                }
            }
        }

        // 5. Messages & Honest Error Banner
        if (session.messages.isEmpty()) {
            CairnSunkenBox {
                Text(
                    text = "Cloud AI Hub keeps all credentials on your host server, shows exact outgoing redacted context before sending, preserves messages if you switch models, and executes actions only after your approval.",
                    style = MaterialTheme.typography.bodySmall,
                    color = style.text2
                )
            }
        } else {
            session.messages.takeLast(14).forEach { msg ->
                Surface(
                    shape = RoundedCornerShape(style.controlCorner),
                    color = if (msg.role == "user") style.emberSoft else style.surfaceSunken,
                    border = BorderStroke(1.dp, style.line),
                    modifier = Modifier.fillMaxWidth(),
                    tonalElevation = 0.dp
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = when (msg.role) {
                                "user" -> "You"
                                "system" -> "Session Notice"
                                else -> "${msg.providerId.orEmpty()} · ${msg.modelId.orEmpty()}"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = style.text2
                        )
                        Text(msg.text, style = MaterialTheme.typography.bodySmall, color = style.text)
                        msg.harnessTrace?.let { tr ->
                            Text(
                                text = "Harness: ${tr.adapterProtocol} · ${tr.toolCallsMode} · ${tr.stepsExecuted} step(s)" +
                                    if (tr.readOnlyChecks.isNotEmpty()) " · ${tr.readOnlyChecks.size} check(s)" else "",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = CairnMonoFamily,
                                color = style.text2
                            )
                        }
                    }
                }
            }
        }

        session.lastError?.let { err ->
            CairnSunkenBox(borderColor = style.danger) {
                Text("${err.code}: ${err.message}", style = MaterialTheme.typography.bodySmall, color = style.danger)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (!err.failedPrompt.isNullOrBlank()) {
                        CairnSecondaryButton(
                            onClick = { onSendPrompt(err.failedPrompt) },
                            modifier = Modifier.weight(1f)
                        ) { Text("Retry") }
                    }
                    CairnSecondaryButton(
                        onClick = onSwitchToOfflineHelper,
                        modifier = Modifier.weight(1f)
                    ) { Text("Offline Helper") }
                }
            }
        }

        // 6. Composer
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = session.draftPrompt,
                onValueChange = onUpdateDraftPrompt,
                placeholder = { Text("Plan goal, reminder, or plugin...") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            if (!session.inFlightRequestId.isNullOrBlank()) {
                CairnSecondaryButton(onClick = onCancelRequest) { Text("Cancel") }
            } else {
                CairnPrimaryButton(
                    onClick = { onSendPrompt(null) },
                    enabled = session.draftPrompt.isNotBlank()
                ) { Text("Send") }
            }
        }

        if (session.messages.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Hidden reasoning never transfers across models.",
                    style = MaterialTheme.typography.labelSmall,
                    color = style.text2
                )
                CairnSecondaryButton(
                    onClick = onResetThread,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                ) { Text("Reset", style = MaterialTheme.typography.labelSmall) }
            }
        }
    }
}
