package com.selfcarehero.nativeapp.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.selfcarehero.nativeapp.plugins.PluginNodeDef
import com.selfcarehero.nativeapp.plugins.PluginNodeType
import com.selfcarehero.nativeapp.plugins.PluginRecordItem
import com.selfcarehero.nativeapp.plugins.PluginRenderResult

@Composable
fun PluginDeclarativeRenderer(
    pluginId: String,
    renderResult: PluginRenderResult,
    initialValues: Map<String, String> = renderResult.resolvedVariables,
    compact: Boolean = false,
    onExecuteAction: (nodeId: String, inputs: Map<String, String>, cancelled: Boolean) -> Unit,
    onDeleteRecord: ((nodeId: String, recordId: String) -> Unit)? = null
) {
    val formValues = remember(pluginId) {
        mutableStateMapOf<String, String>().apply {
            putAll(initialValues)
        }
    }

    LaunchedEffect(pluginId, renderResult.resolvedVariables) {
        renderResult.resolvedVariables.forEach { (k, v) ->
            if (!formValues.containsKey(k)) {
                formValues[k] = v
            }
        }
    }

    if (!renderResult.ok) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .semantics { liveRegion = LiveRegionMode.Polite },
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.errorContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error)
        ) {
            Text(
                text = renderResult.errorMessage ?: "Plugin render failed validation bounds.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.padding(12.dp)
            )
        }
        return
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        renderResult.visibleNodes.forEach { rendered ->
            val node = rendered.node
            val listVar = node.listVariable
            val listItems = if (!listVar.isNullOrBlank()) {
                renderResult.listItems[listVar].orEmpty()
            } else {
                emptyList()
            }
            val records = if (!listVar.isNullOrBlank()) {
                renderResult.records[listVar].orEmpty()
            } else {
                emptyList()
            }

            PluginNodeCard(
                node = node,
                resolvedTitle = rendered.resolvedTitle,
                resolvedBody = rendered.resolvedBody,
                formValues = formValues,
                listItems = listItems,
                records = records,
                compact = compact,
                onFieldChange = { key, value -> formValues[key] = value },
                onExecute = { cancelled ->
                    onExecuteAction(node.nodeId, formValues.toMap(), cancelled)
                },
                onDeleteRecord = onDeleteRecord?.let { handler ->
                    { recId -> handler(node.nodeId, recId) }
                }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PluginNodeCard(
    node: PluginNodeDef,
    resolvedTitle: String,
    resolvedBody: String,
    formValues: Map<String, String>,
    listItems: List<String>,
    records: List<PluginRecordItem>,
    compact: Boolean,
    onFieldChange: (String, String) -> Unit,
    onExecute: (Boolean) -> Unit,
    onDeleteRecord: ((String) -> Unit)?
) {
    val nodeType = PluginNodeType.fromId(node.type)
    var fieldErrors by remember(node.nodeId) { mutableStateOf<Map<String, String>>(emptyMap()) }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .semantics {
                contentDescription = node.accessibilityLabel?.takeIf { it.isNotBlank() } ?: resolvedTitle
            },
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = resolvedTitle,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (resolvedBody.isNotBlank()) {
                        Text(
                            text = resolvedBody,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                }
                when (nodeType) {
                    PluginNodeType.CARD -> Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                    PluginNodeType.LIST -> Icon(
                        imageVector = Icons.Default.List,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                    else -> Unit
                }
            }

            if (nodeType == PluginNodeType.FORM && !node.fields.isNullOrEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    node.fields.forEach { field ->
                        val currentVal = formValues[field.targetVariable].orEmpty()
                        val err = fieldErrors[field.targetVariable]

                        if (field.valueType == "boolean") {
                            val checked = currentVal == "true"
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp),
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = field.label,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Switch(
                                        checked = checked,
                                        onCheckedChange = { onChecked ->
                                            onFieldChange(field.targetVariable, if (onChecked) "true" else "false")
                                            fieldErrors = fieldErrors - field.targetVariable
                                        }
                                    )
                                }
                            }
                        } else {
                            val isNumeric = field.valueType == "number" || field.valueType == "duration_minutes"
                            OutlinedTextField(
                                value = currentVal,
                                onValueChange = { next ->
                                    onFieldChange(field.targetVariable, next)
                                    if (err != null) fieldErrors = fieldErrors - field.targetVariable
                                },
                                label = { Text(field.label) },
                                placeholder = field.placeholder?.let { ph -> { Text(ph) } },
                                isError = err != null,
                                supportingText = err?.let { msg -> { Text(msg) } },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = if (isNumeric) KeyboardType.Number else KeyboardType.Text
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .semantics {
                                        field.accessibilityHint?.takeIf { it.isNotBlank() }?.let {
                                            contentDescription = "${field.label}: $it"
                                        }
                                    }
                            )
                        }
                    }
                }
            }

            if (nodeType == PluginNodeType.LIST) {
                if (records.isEmpty() && listItems.isEmpty()) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Text(
                            text = "No saved plugin entries yet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                } else if (records.isNotEmpty()) {
                    val displayRecs = if (compact) records.take(3) else records
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        displayRecs.forEach { rec ->
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = rec.summary,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (onDeleteRecord != null) {
                                        IconButton(
                                            onClick = { onDeleteRecord(rec.id) },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Delete,
                                                contentDescription = "Delete plugin record ${rec.summary}",
                                                tint = MaterialTheme.colorScheme.error
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    val displayItems = if (compact) listItems.take(3) else listItems
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        displayItems.forEach { line ->
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Text(
                                    text = line,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (nodeType in setOf(
                    PluginNodeType.FORM,
                    PluginNodeType.STATE_WRITE,
                    PluginNodeType.VARIABLE_SET,
                    PluginNodeType.HOST_ACTION,
                    PluginNodeType.NAVIGATE,
                    PluginNodeType.CONFIRMATION
                )
            ) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            val errors = linkedMapOf<String, String>()
                            node.fields.orEmpty().forEach { f ->
                                val raw = formValues[f.targetVariable].orEmpty().trim()
                                if (f.required && raw.isEmpty()) {
                                    errors[f.targetVariable] = "${f.label} is required"
                                } else if (raw.isNotEmpty() &&
                                    (f.valueType == "number" || f.valueType == "duration_minutes") &&
                                    raw.toDoubleOrNull() == null
                                ) {
                                    errors[f.targetVariable] = "Enter a valid number"
                                }
                            }
                            if (errors.isNotEmpty()) {
                                fieldErrors = errors
                            } else {
                                onExecute(false)
                            }
                        },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        val icon = when (nodeType) {
                            PluginNodeType.NAVIGATE -> Icons.AutoMirrored.Filled.ArrowForward
                            PluginNodeType.HOST_ACTION -> Icons.Default.Send
                            else -> Icons.Default.Check
                        }
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = node.actionLabel?.takeIf { it.isNotBlank() } ?: "Run Action",
                            modifier = Modifier.padding(start = 6.dp)
                        )
                    }

                    if (nodeType == PluginNodeType.CONFIRMATION) {
                        OutlinedButton(
                            onClick = { onExecute(true) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Cancel",
                                modifier = Modifier.padding(start = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
