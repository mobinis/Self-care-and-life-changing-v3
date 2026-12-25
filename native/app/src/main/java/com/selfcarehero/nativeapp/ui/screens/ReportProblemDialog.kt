package com.selfcarehero.nativeapp.ui.screens

import android.os.Build
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.selfcarehero.nativeapp.BuildConfig
import com.selfcarehero.nativeapp.domain.BugReportCategory
import com.selfcarehero.nativeapp.domain.BugReportEngine
import java.time.Instant
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.semantics.Role

/**
 * Native "Report a problem" dialog with default redaction preview, explicit
 * attachment consent, zero raw DB attachment, and local clipboard export.
 * Never silently sends reports to GitHub.
 */
@Composable
fun ReportProblemDialog(
    activeRoute: String,
    subArea: String = "",
    onDismiss: () -> Unit,
    onSavedMessage: (String) -> Unit = {}
) {
    val clipboard = LocalClipboardManager.current
    val config = LocalConfiguration.current
    var category by remember { mutableStateOf(BugReportCategory.BROKEN_ACTION) }
    var expected by remember { mutableStateOf("") }
    var actual by remember { mutableStateOf("") }
    var repro by remember { mutableStateOf("") }
    var includeShotMeta by remember { mutableStateOf(false) }
    var includeRecordingOptIn by remember { mutableStateOf(false) }
    var showPreview by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf("") }

    val draft = remember(category, activeRoute, subArea, expected, actual, repro, includeShotMeta, includeRecordingOptIn) {
        BugReportEngine.buildSanitizedReport(
            category = category,
            route = activeRoute,
            subArea = subArea,
            appVersion = BuildConfig.VERSION_NAME,
            buildSha = BuildConfig.GIT_COMMIT_SHA,
            androidVersion = "API ${Build.VERSION.SDK_INT} (${Build.VERSION.RELEASE})",
            deviceModel = "${Build.MANUFACTURER} ${Build.MODEL}",
            screenSpec = "${config.screenWidthDp}x${config.screenHeightDp}dp @ ${config.densityDpi}dpi",
            expectedBehavior = expected,
            actualBehavior = actual,
            reproSteps = repro,
            includeScreenshotNotice = includeShotMeta,
            includeRecordingOptIn = includeRecordingOptIn,
            nowIso = Instant.now().toString()
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Report a Problem ($activeRoute)") },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "PINs, API keys, tokens, emails, financial amounts, and private notes are redacted by default. Raw database files and full app state are never attached.",
                    style = MaterialTheme.typography.bodySmall
                )
                if (!showPreview) {
                    Text("Category", style = MaterialTheme.typography.labelMedium)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        BugReportCategory.entries.forEach { entry ->
                            FilterChip(
                                selected = category == entry,
                                onClick = { category = entry },
                                label = { Text(entry.label) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = expected,
                        onValueChange = { expected = it },
                        label = { Text("Expected behavior") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = actual,
                        onValueChange = { actual = it },
                        label = { Text("Actual behavior *") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = repro,
                        onValueChange = { repro = it },
                        label = { Text("Reproduction steps") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .toggleable(
                                value = includeShotMeta,
                                role = Role.Checkbox,
                                onValueChange = { includeShotMeta = it }
                            ),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(checked = includeShotMeta, onCheckedChange = null)
                        Text("Include screen metadata notice", style = MaterialTheme.typography.bodySmall)
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .toggleable(
                                value = includeRecordingOptIn,
                                role = Role.Checkbox,
                                onValueChange = { includeRecordingOptIn = it }
                            ),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(checked = includeRecordingOptIn, onCheckedChange = null)
                        Text("Opt-in recording note (manual only)", style = MaterialTheme.typography.bodySmall)
                    }
                    if (errorMsg.isNotBlank()) {
                        Text(errorMsg, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                } else {
                    Text(
                        BugReportEngine.formatMarkdown(draft),
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(4.dp)
                    )
                }
            }
        },
        confirmButton = {
            if (!showPreview) {
                TextButton(
                    onClick = {
                        if (actual.isBlank()) {
                            errorMsg = "Please describe what happened."
                        } else {
                            errorMsg = ""
                            showPreview = true
                        }
                    }
                ) { Text("Preview") }
            } else {
                TextButton(
                    onClick = {
                        clipboard.setText(AnnotatedString(BugReportEngine.formatMarkdown(draft)))
                        onSavedMessage("Copied sanitized bug report (${draft.fingerprint}).")
                        onDismiss()
                    }
                ) { Text("Copy Sanitized Report") }
            }
        },
        dismissButton = {
            TextButton(onClick = { if (showPreview) showPreview = false else onDismiss() }) {
                Text(if (showPreview) "Edit" else "Close")
            }
        }
    )
}
