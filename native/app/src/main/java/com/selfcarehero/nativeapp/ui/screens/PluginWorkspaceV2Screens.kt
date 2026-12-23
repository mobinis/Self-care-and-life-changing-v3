package com.selfcarehero.nativeapp.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.selfcarehero.nativeapp.plugins.PluginWorkspaceRuntimeState
import com.selfcarehero.nativeapp.plugins.PluginWorkspaceV2Package
import com.selfcarehero.nativeapp.plugins.PluginWorkspaceV2Runtime
import com.selfcarehero.nativeapp.plugins.ScopedCairnSnapshotForPlugin
import com.selfcarehero.nativeapp.plugins.WorkspaceBlockType
import com.selfcarehero.nativeapp.plugins.WorkspaceFieldType
import com.selfcarehero.nativeapp.ui.SanctuaryViewModel
import com.selfcarehero.nativeapp.ui.approvePluginV2CairnAction
import com.selfcarehero.nativeapp.ui.components.CairnCard
import com.selfcarehero.nativeapp.ui.components.CairnPrimaryButton
import com.selfcarehero.nativeapp.ui.components.CairnProgressTrack
import com.selfcarehero.nativeapp.ui.components.CairnSecondaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSelectChip
import com.selfcarehero.nativeapp.ui.components.CairnSunkenBox
import com.selfcarehero.nativeapp.ui.loadInstalledPluginV2IntoBuilder
import com.selfcarehero.nativeapp.ui.navigatePluginV2Screen
import com.selfcarehero.nativeapp.ui.rejectPluginV2CairnAction
import com.selfcarehero.nativeapp.ui.scopedCairnSnapshotForPluginV2
import com.selfcarehero.nativeapp.ui.setPluginV2Variable
import com.selfcarehero.nativeapp.ui.submitPluginV2FormOrWorkflow
import com.selfcarehero.nativeapp.ui.updatePluginV2SearchAndFilter
import com.selfcarehero.nativeapp.ui.theme.CairnMonoFamily
import com.selfcarehero.nativeapp.ui.theme.LocalSanctuaryStyle
import kotlinx.coroutines.delay

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PluginWorkspaceV2RunnerScreen(
    viewModel: SanctuaryViewModel,
    onOpenHub: () -> Unit,
    onOpenVisualStudio: () -> Unit
) {
    val style = LocalSanctuaryStyle.current
    val activePkg by viewModel.activePluginV2Package.collectAsState()
    val activeState by viewModel.activePluginV2State.collectAsState()
    val registry by viewModel.pluginV2Registry.collectAsState()
    val pendingActions by viewModel.pendingPluginV2CairnActions.collectAsState()

    val pkg = activePkg
    val state = activeState
    val installed = pkg?.let { p -> registry.firstOrNull { it.pluginId == p.pluginId } }

    if (pkg == null || state == null || installed == null) {
        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("No active Plugin Workspace selected.", style = MaterialTheme.typography.titleMedium, color = style.text)
            CairnPrimaryButton(onClick = onOpenHub, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Text("Open Plugin Hub")
            }
        }
        return
    }

    val scopedCairn = remember(installed.grantedCapabilities, viewModel.appState.collectAsState().value) {
        viewModel.scopedCairnSnapshotForPluginV2(pkg.pluginId)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("PLUGIN WORKSPACE · v${pkg.version}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = style.emberText)
                Text(pkg.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, color = style.text, modifier = Modifier.semantics { heading() })
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                CairnSecondaryButton(
                    onClick = {
                        viewModel.loadInstalledPluginV2IntoBuilder(pkg.pluginId)
                        onOpenVisualStudio()
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Edit") }
                CairnSecondaryButton(
                    onClick = onOpenHub,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Hub") }
            }
        }

        // Pending Cairn Write Confirmations from Plugin Workflows
        val pluginPending = pendingActions.filter { it.pluginId == pkg.pluginId }
        if (pluginPending.isNotEmpty()) {
            pluginPending.forEach { act ->
                Surface(
                    shape = RoundedCornerShape(style.controlCorner),
                    color = style.warnSoft,
                    border = BorderStroke(1.dp, style.warn),
                    tonalElevation = 0.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Confirm Cairn action", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = style.warn)
                        Text(act.summary, style = MaterialTheme.typography.bodySmall, color = style.text)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            CairnPrimaryButton(
                                onClick = { viewModel.approvePluginV2CairnAction(act.actionId) },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) { Text("Approve") }
                            CairnSecondaryButton(
                                onClick = { viewModel.rejectPluginV2CairnAction(act.actionId) },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) { Text("Decline") }
                        }
                    }
                }
            }
        }

        PluginWorkspaceV2RuntimeView(
            pkg = pkg,
            runtimeState = state,
            grantedCapabilities = installed.grantedCapabilities.toSet(),
            scopedCairn = scopedCairn,
            onNavigateScreen = { targetId -> viewModel.navigatePluginV2Screen(pkg.pluginId, targetId) },
            onSearchFilterChange = { q, fField, fVal -> viewModel.updatePluginV2SearchAndFilter(pkg.pluginId, q, fField, fVal) },
            onVariableChange = { k, v -> viewModel.setPluginV2Variable(pkg.pluginId, k, v) },
            onTriggerWorkflow = { wfId, colId, inputs ->
                viewModel.submitPluginV2FormOrWorkflow(pkg.pluginId, wfId, colId, inputs)
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PluginWorkspaceV2RuntimeView(
    pkg: PluginWorkspaceV2Package,
    runtimeState: PluginWorkspaceRuntimeState,
    grantedCapabilities: Set<String>,
    scopedCairn: ScopedCairnSnapshotForPlugin,
    onNavigateScreen: (String) -> Unit,
    onSearchFilterChange: (String, String?, String?) -> Unit,
    onVariableChange: (String, String) -> Unit,
    onTriggerWorkflow: (workflowId: String, collectionId: String, inputs: Map<String, String>) -> Unit
) {
    val style = LocalSanctuaryStyle.current
    val activeScreen = pkg.screens.firstOrNull { it.id == runtimeState.activeScreenId } ?: pkg.screens.firstOrNull()

    // Multi-screen navigation bar
    if (pkg.screens.size > 1) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            pkg.screens.forEach { scr ->
                val isSelected = scr.id == activeScreen?.id
                CairnSelectChip(
                    label = scr.title,
                    selected = isSelected,
                    isEmberHighlight = true,
                    onClick = { onNavigateScreen(scr.id) },
                    modifier = Modifier.semantics {
                        role = Role.Tab
                        selected = isSelected
                    }
                )
            }
        }
    }

    if (activeScreen == null) {
        Text("This workspace has no screens yet.", style = MaterialTheme.typography.bodySmall, color = style.text2)
        return
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        activeScreen.blocks.forEach { block ->
            if (block.visibleWhen != null && !PluginWorkspaceV2Runtime.evaluateCondition(block.visibleWhen, runtimeState.variables, emptyMap())) {
                return@forEach
            }
            when (block.type) {
                WorkspaceBlockType.METRIC_SUMMARY.id -> {
                    val value = runtimeState.variables[block.variableKey] ?: "0"
                    CairnCard {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(block.title, style = MaterialTheme.typography.labelLarge, color = style.text2)
                            Text(
                                text = "$value ${block.unitLabel}".trim(),
                                style = MaterialTheme.typography.headlineMedium,
                                fontFamily = CairnMonoFamily,
                                fontWeight = FontWeight.SemiBold,
                                color = style.emberText
                            )
                            if (block.subtitle.isNotBlank()) {
                                Text(block.subtitle, style = MaterialTheme.typography.bodySmall, color = style.text2)
                            }
                        }
                    }
                }
                WorkspaceBlockType.PROGRESS_BAR.id -> {
                    val current = runtimeState.variables[block.variableKey]?.toFloatOrNull() ?: 0f
                    val maxVal = (runtimeState.variables[block.targetMaxVariable]?.toFloatOrNull() ?: 100f).coerceAtLeast(1f)
                    val ratio = (current / maxVal).coerceIn(0f, 1f)
                    CairnCard {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(block.title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = style.text)
                                Text("${(ratio * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, fontFamily = CairnMonoFamily, color = style.emberText)
                            }
                            CairnProgressTrack(
                                progress = ratio,
                                modifier = Modifier.fillMaxWidth(),
                                indicatorColor = style.ember,
                                trackColor = style.surfaceSunken
                            )
                        }
                    }
                }
                WorkspaceBlockType.CARD.id -> {
                    CairnSunkenBox(contentPadding = PaddingValues(12.dp)) {
                        Text(block.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = style.text)
                        val body = PluginWorkspaceV2Runtime.interpolateTemplate(block.body, runtimeState.variables, emptyMap())
                        if (body.isNotBlank()) {
                            Text(body, style = MaterialTheme.typography.bodySmall, color = style.text2)
                        }
                    }
                }
                WorkspaceBlockType.FORM.id -> {
                    val schema = pkg.collections.firstOrNull { it.id == block.collectionId }
                    if (schema != null) {
                        val fieldValues = remember(block.id, schema.id) {
                            mutableStateMapOf<String, String>().apply {
                                schema.fields.forEach { f -> put(f.key, f.defaultValue) }
                            }
                        }
                        CairnCard {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(block.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = style.text)
                                schema.fields.forEach { field ->
                                    when (field.type) {
                                        WorkspaceFieldType.CHOICE.id -> {
                                            Text(field.label, style = MaterialTheme.typography.labelMedium, color = style.text2)
                                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                field.options.forEach { opt ->
                                                    CairnSelectChip(
                                                        label = opt,
                                                        selected = fieldValues[field.key] == opt,
                                                        isEmberHighlight = true,
                                                        onClick = { fieldValues[field.key] = opt }
                                                    )
                                                }
                                            }
                                        }
                                        WorkspaceFieldType.RELATION_CAIRN.id -> {
                                            val options = when (field.targetCairnArea) {
                                                "goals" -> scopedCairn.goals
                                                "tasks_timeblocks" -> scopedCairn.tasksAndTimeBlocks
                                                "habits_routines" -> scopedCairn.habitsAndRoutines
                                                "learning" -> scopedCairn.learningRecords
                                                "reminders" -> scopedCairn.remindersSummary
                                                else -> emptyList()
                                            }
                                            Text(field.label, style = MaterialTheme.typography.labelMedium, color = style.text2)
                                            if (options.isEmpty()) {
                                                Text(
                                                    text = "Permission not granted or no Cairn ${field.targetCairnArea ?: "items"} found yet.",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = style.text2
                                                )
                                            } else {
                                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                    options.take(6).forEach { opt ->
                                                        CairnSelectChip(
                                                            label = opt.title.take(28),
                                                            selected = fieldValues[field.key] == opt.entityId,
                                                            onClick = { fieldValues[field.key] = opt.entityId }
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                        else -> {
                                            OutlinedTextField(
                                                value = fieldValues[field.key].orEmpty(),
                                                onValueChange = { fieldValues[field.key] = it },
                                                label = { Text(if (field.required) "${field.label} *" else field.label) },
                                                singleLine = field.type != WorkspaceFieldType.MULTILINE.id,
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                        }
                                    }
                                }
                                CairnPrimaryButton(
                                    onClick = {
                                        onTriggerWorkflow(block.workflowId, schema.id, fieldValues.toMap())
                                        schema.fields.forEach { f -> fieldValues[f.key] = f.defaultValue }
                                    },
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                ) { Text(block.actionLabel.ifBlank { "Save Entry" }) }
                            }
                        }
                    }
                }
                WorkspaceBlockType.SEARCH_FILTER_BAR.id -> {
                    CairnSunkenBox(contentPadding = PaddingValues(10.dp)) {
                        OutlinedTextField(
                            value = runtimeState.activeSearchQuery,
                            onValueChange = { onSearchFilterChange(it, null, null) },
                            label = { Text(block.title.ifBlank { "Search records..." }) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (block.filterField.isNotBlank() && block.filterOptions.isNotEmpty()) {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                (listOf("All") + block.filterOptions).forEach { opt ->
                                    val cur = runtimeState.activeFilters[block.filterField] ?: "All"
                                    CairnSelectChip(
                                        label = opt,
                                        selected = cur == opt,
                                        onClick = { onSearchFilterChange(runtimeState.activeSearchQuery, block.filterField, opt) }
                                    )
                                }
                            }
                        }
                    }
                }
                WorkspaceBlockType.RECORD_LIST.id -> {
                    val schema = pkg.collections.firstOrNull { it.id == block.collectionId }
                    val records = if (schema != null) {
                        PluginWorkspaceV2Runtime.queryRecords(
                            state = runtimeState,
                            schema = schema,
                            searchQuery = runtimeState.activeSearchQuery,
                            filters = runtimeState.activeFilters
                        )
                    } else {
                        runtimeState.recordsByCollection[block.collectionId].orEmpty()
                    }
                    CairnCard {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("${block.title} (${records.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = style.text)
                            if (records.isEmpty()) {
                                Text("No matching records yet.", style = MaterialTheme.typography.bodySmall, color = style.text2)
                            } else {
                                records.take(20).forEach { rec ->
                                    val primary = rec.fields[schema?.primaryDisplayField ?: "title"]
                                        ?: rec.fields.values.firstOrNull().orEmpty()
                                    val secondary = schema?.secondaryDisplayField?.takeIf { it.isNotBlank() }?.let { rec.fields[it] }.orEmpty()
                                    CairnSunkenBox(contentPadding = PaddingValues(8.dp)) {
                                        Text(primary, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Medium, color = style.text)
                                        if (secondary.isNotBlank()) {
                                            Text(secondary, style = MaterialTheme.typography.labelSmall, color = style.text2)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                WorkspaceBlockType.TIMER.id -> {
                    var remainingSec by remember(block.id) { mutableIntStateOf(block.timerMinutes.coerceIn(1, 180) * 60) }
                    var running by remember(block.id) { mutableStateOf(false) }
                    LaunchedEffect(running) {
                        while (running && remainingSec > 0) {
                            delay(1000L)
                            remainingSec -= 1
                        }
                        if (running && remainingSec == 0) running = false
                    }
                    CairnCard {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(block.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = style.text)
                            Text(
                                text = "%02d:%02d".format(java.util.Locale.US, remainingSec / 60, remainingSec % 60),
                                style = MaterialTheme.typography.headlineLarge,
                                fontFamily = CairnMonoFamily,
                                fontWeight = FontWeight.SemiBold,
                                color = style.emberText
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                CairnPrimaryButton(
                                    onClick = { running = !running },
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                ) { Text(if (running) "Pause" else "Start") }
                                CairnSecondaryButton(
                                    onClick = {
                                        running = false
                                        remainingSec = block.timerMinutes.coerceIn(1, 180) * 60
                                    },
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                ) { Text("Reset") }
                            }
                        }
                    }
                }
                WorkspaceBlockType.ACTION_BUTTON.id -> {
                    CairnPrimaryButton(
                        onClick = { onTriggerWorkflow(block.workflowId, block.collectionId, emptyMap()) },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) { Text(block.actionLabel.ifBlank { block.title }) }
                }
                WorkspaceBlockType.NAV_LINK.id -> {
                    CairnSecondaryButton(
                        onClick = { if (block.targetScreenId.isNotBlank()) onNavigateScreen(block.targetScreenId) },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) { Text(block.actionLabel.ifBlank { block.title }) }
                }
                WorkspaceBlockType.SETTINGS_GROUP.id -> {
                    CairnCard {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(block.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = style.text)
                            block.settingKeys.forEach { key ->
                                val vDef = pkg.variables.firstOrNull { it.key == key }
                                OutlinedTextField(
                                    value = runtimeState.variables[key] ?: vDef?.defaultValue.orEmpty(),
                                    onValueChange = { onVariableChange(key, it) },
                                    label = { Text(vDef?.label ?: key) },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
