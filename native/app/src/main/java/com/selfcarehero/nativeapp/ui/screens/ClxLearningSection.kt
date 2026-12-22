package com.selfcarehero.nativeapp.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.ClxLearningEngine
import com.selfcarehero.nativeapp.ui.SanctuaryViewModel
import com.selfcarehero.nativeapp.ui.addClxTimestampNote
import com.selfcarehero.nativeapp.ui.components.CairnCard
import com.selfcarehero.nativeapp.ui.components.CairnPrimaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSecondaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSelectChip
import com.selfcarehero.nativeapp.ui.components.CairnSunkenBox
import com.selfcarehero.nativeapp.ui.importClxPackageJson
import com.selfcarehero.nativeapp.ui.promoteClxNoteToRecall
import com.selfcarehero.nativeapp.ui.selectClxPackage
import com.selfcarehero.nativeapp.ui.submitClxExercise
import com.selfcarehero.nativeapp.ui.theme.CairnMonoFamily
import com.selfcarehero.nativeapp.ui.theme.LocalSanctuaryStyle
import com.selfcarehero.nativeapp.ui.toggleClxUnitComplete

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ClxLearningSection(
    appState: AppState,
    viewModel: SanctuaryViewModel
) {
    val style = LocalSanctuaryStyle.current
    val clipboard = LocalClipboardManager.current
    val library = remember(appState.clxLibrary) {
        ClxLearningEngine.sanitizeLibrary(appState.clxLibrary)
    }
    val packages = remember(library.packages) { library.packages.values.toList() }
    val activePkg = library.packages[library.activePackageId] ?: packages.firstOrNull() ?: return
    val progress = library.progressByPackage[activePkg.manifest.packageId]
    val units = remember(activePkg) { ClxLearningEngine.listUnits(activePkg) }

    var selectedUnitId by rememberSaveable(activePkg.manifest.packageId) {
        mutableStateOf(units.firstOrNull()?.id.orEmpty())
    }
    val activeUnit = units.firstOrNull { it.id == selectedUnitId } ?: units.firstOrNull()

    var tsInput by rememberSaveable { mutableStateOf("01:30") }
    var noteDraft by rememberSaveable { mutableStateOf("") }
    var importJson by rememberSaveable { mutableStateOf("") }
    var showImport by rememberSaveable { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        CairnCard {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Universal .clx Learning Packs",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text
                )
                Text(
                    text = "Portable offline-first packs with timestamped video cues, non-destructive updates, and Clean vs Personal export.",
                    style = MaterialTheme.typography.bodySmall,
                    color = style.text2
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    packages.forEach { pkg ->
                        val active = pkg.manifest.packageId == activePkg.manifest.packageId
                        CairnSelectChip(
                            label = pkg.manifest.title,
                            selected = active,
                            onClick = { viewModel.selectClxPackage(pkg.manifest.packageId) }
                        )
                    }
                }
                activePkg.manifest.nonAdvisoryNote?.let { note ->
                    CairnSunkenBox {
                        Text(note, style = MaterialTheme.typography.labelSmall, color = style.warn)
                    }
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CairnSecondaryButton(
                        onClick = { showImport = !showImport },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) { Text(if (showImport) "Hide Import" else "Import .clx JSON") }
                    CairnSecondaryButton(
                        onClick = {
                            val clean = ClxLearningEngine.exportPackageJson(activePkg, progress, includePersonalArchive = false)
                            clipboard.setText(AnnotatedString(clean))
                            viewModel.showToast("Copied Clean Author Package")
                        },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) { Text("Clean Export") }
                    CairnSecondaryButton(
                        onClick = {
                            val personal = ClxLearningEngine.exportPackageJson(activePkg, progress, includePersonalArchive = true)
                            clipboard.setText(AnnotatedString(personal))
                            viewModel.showToast("Copied Personal Study Archive")
                        },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) { Text("Personal Export") }
                }
            }
        }

        if (showImport) {
            CairnCard {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = importJson,
                        onValueChange = { importJson = it },
                        label = { Text("Paste .clx.json package") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 3
                    )
                    CairnPrimaryButton(
                        onClick = {
                            val (ok, _) = viewModel.importClxPackageJson(importJson)
                            if (ok) {
                                importJson = ""
                                showImport = false
                            }
                        },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) { Text("Validate & Import") }
                }
            }
        }

        if (activeUnit != null) {
            val done = activeUnit.id in progress?.completedUnitIds.orEmpty()
            val unitNotes = progress?.timestampNotes.orEmpty()
                .filter { it.unitId == activeUnit.id }
                .sortedBy { it.seconds }

            CairnCard {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = activeUnit.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = style.text
                            )
                            Text(
                                text = "v${activePkg.manifest.contentVersion} · ${activeUnit.durationMinutes} min · ${activePkg.manifest.offlineCapabilities}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                                color = style.text3
                            )
                        }
                        CairnPrimaryButton(
                            onClick = { viewModel.toggleClxUnitComplete(activePkg.manifest.packageId, activeUnit.id) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) { Text(if (done) "Completed" else "Complete") }
                    }
                    Text(activeUnit.summaryMarkdown, style = MaterialTheme.typography.bodySmall, color = style.text)
                    activeUnit.mediaSlots.forEach { slot ->
                        CairnSunkenBox {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(slot.label, style = MaterialTheme.typography.labelMedium, color = style.text)
                                Text(
                                    text = if (slot.requiresInternet) "Requires Internet" else "Offline Asset Slot",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                                    color = if (slot.requiresInternet) style.warn else style.ok
                                )
                            }
                        }
                    }

                    Text(
                        text = "Timestamped Cue Notes (mm:ss -> Recall)",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text2
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = tsInput,
                            onValueChange = { tsInput = it },
                            label = { Text("mm:ss") },
                            modifier = Modifier.weight(0.32f),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = noteDraft,
                            onValueChange = { noteDraft = it },
                            label = { Text("Cue note") },
                            modifier = Modifier.weight(0.68f),
                            singleLine = true
                        )
                    }
                    CairnSecondaryButton(
                        onClick = {
                            if (noteDraft.isNotBlank()) {
                                viewModel.addClxTimestampNote(
                                    activePkg.manifest.packageId,
                                    activeUnit.id,
                                    ClxLearningEngine.parseTimestampSeconds(tsInput),
                                    noteDraft
                                )
                                noteDraft = ""
                            }
                        },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) { Text("Save Timestamp Cue") }

                    unitNotes.forEach { n ->
                        CairnSunkenBox {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${ClxLearningEngine.formatMmSs(n.seconds)} · ${n.text}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = style.text,
                                    modifier = Modifier.weight(1f)
                                )
                                CairnSecondaryButton(
                                    onClick = { viewModel.promoteClxNoteToRecall(activePkg.manifest.packageId, n.id) },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text(if (n.promotedToRecallId != null) "Saved" else "To Recall")
                                }
                            }
                        }
                    }

                    Text(
                        text = "Practice Check: ${activeUnit.exercise.prompt}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = style.text
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        activeUnit.exercise.options.forEachIndexed { idx, opt ->
                            CairnSecondaryButton(
                                onClick = {
                                    viewModel.submitClxExercise(activePkg.manifest.packageId, activeUnit.exercise.id, idx)
                                },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) { Text("${idx + 1}. $opt") }
                        }
                        if (activeUnit.exercise.options.isEmpty()) {
                            CairnPrimaryButton(
                                onClick = {
                                    viewModel.submitClxExercise(activePkg.manifest.packageId, activeUnit.exercise.id, null)
                                },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) { Text("Record Self-Check") }
                        }
                    }
                }
            }
        }
    }
}
