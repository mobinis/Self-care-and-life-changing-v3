package com.selfcarehero.nativeapp.ui

import com.selfcarehero.nativeapp.data.VaultLoadState
import com.selfcarehero.nativeapp.domain.ClxExerciseResult
import com.selfcarehero.nativeapp.domain.ClxImportDiff
import com.selfcarehero.nativeapp.domain.ClxLearningEngine
import com.selfcarehero.nativeapp.domain.ClxPackageProgress
import com.selfcarehero.nativeapp.domain.ClxTimestampNote
import com.selfcarehero.nativeapp.domain.ClxValidationResult
import com.selfcarehero.nativeapp.domain.DateTimeUtils

private fun SanctuaryViewModel.isClxVaultLocked(): Boolean {
    if (vaultLoadState.value is VaultLoadState.LockedOrCorrupt) {
        showToast("Vault is locked or unreadable — unlock before modifying learning packs.")
        return true
    }
    return false
}

fun SanctuaryViewModel.selectClxPackage(packageId: String) {
    if (isClxVaultLocked()) return
    val nowMs = System.currentTimeMillis()
    updateState(rescheduleAlarms = false) { s ->
        val lib = ClxLearningEngine.sanitizeLibrary(s.clxLibrary)
        if (!lib.packages.containsKey(packageId)) return@updateState s
        s.copy(clxLibrary = lib.copy(activePackageId = packageId, updatedAtMs = nowMs))
    }
}

fun SanctuaryViewModel.importClxPackageJson(rawJson: String): Pair<Boolean, String> {
    if (isClxVaultLocked()) return false to "Vault locked"
    val validated = ClxLearningEngine.validatePackageJson(rawJson)
    if (validated is ClxValidationResult.Invalid) {
        showToast(validated.error)
        return false to validated.error
    }
    val pkg = (validated as ClxValidationResult.Valid).pkg
    val nowMs = System.currentTimeMillis()
    var diffSummary: ClxImportDiff? = null
    updateState(rescheduleAlarms = false) { s ->
        val lib = ClxLearningEngine.sanitizeLibrary(s.clxLibrary)
        val (next, diff) = ClxLearningEngine.applyNonDestructiveImport(lib, pkg, nowMs)
        diffSummary = diff
        s.copy(clxLibrary = next)
    }
    val d = diffSummary
    val msg = if (d != null) {
        "Imported ${pkg.manifest.title} (+${d.addedUnitIds.size} new, ${d.preservedProgressCount} completed preserved)"
    } else {
        "Imported ${pkg.manifest.title}"
    }
    showToast(msg)
    return true to msg
}

fun SanctuaryViewModel.toggleClxUnitComplete(packageId: String, unitId: String) {
    if (isClxVaultLocked()) return
    val nowMs = System.currentTimeMillis()
    updateState(rescheduleAlarms = false) { s ->
        val lib = ClxLearningEngine.sanitizeLibrary(s.clxLibrary)
        if (!lib.packages.containsKey(packageId)) return@updateState s
        val prog = lib.progressByPackage[packageId] ?: ClxPackageProgress(updatedAtMs = nowMs)
        val nextDone = if (unitId in prog.completedUnitIds) {
            prog.completedUnitIds.filter { it != unitId }
        } else {
            prog.completedUnitIds + unitId
        }
        s.copy(
            clxLibrary = lib.copy(
                progressByPackage = lib.progressByPackage + (
                    packageId to prog.copy(
                        completedUnitIds = nextDone,
                        lastUnitId = unitId,
                        updatedAtMs = nowMs
                    )
                ),
                updatedAtMs = nowMs
            )
        )
    }
}

fun SanctuaryViewModel.addClxTimestampNote(
    packageId: String,
    unitId: String,
    seconds: Int,
    text: String
) {
    if (isClxVaultLocked() || text.isBlank()) return
    val nowMs = System.currentTimeMillis()
    val noteId = DateTimeUtils.nextUniqueId("clx_note")
    updateState(rescheduleAlarms = false) { s ->
        val lib = ClxLearningEngine.sanitizeLibrary(s.clxLibrary)
        if (!lib.packages.containsKey(packageId)) return@updateState s
        val prog = lib.progressByPackage[packageId] ?: ClxPackageProgress(updatedAtMs = nowMs)
        val note = ClxTimestampNote(
            id = noteId,
            packageId = packageId,
            unitId = unitId,
            seconds = seconds.coerceIn(0, 86_400),
            text = text.trim().take(600),
            createdAtMs = nowMs
        )
        s.copy(
            clxLibrary = lib.copy(
                progressByPackage = lib.progressByPackage + (
                    packageId to prog.copy(
                        timestampNotes = prog.timestampNotes + note,
                        updatedAtMs = nowMs
                    )
                ),
                updatedAtMs = nowMs
            )
        )
    }
    showToast("Saved timestamped note")
}

fun SanctuaryViewModel.promoteClxNoteToRecall(packageId: String, noteId: String): Boolean {
    if (isClxVaultLocked()) return false
    val lib = ClxLearningEngine.sanitizeLibrary(appState.value.clxLibrary)
    val pkg = lib.packages[packageId] ?: return false
    val note = lib.progressByPackage[packageId]?.timestampNotes?.firstOrNull { it.id == noteId } ?: return false
    val label = "${pkg.manifest.title} @ ${ClxLearningEngine.formatMmSs(note.seconds)}"
    addLearnedItem(
        title = label,
        takeaway = note.text,
        pillarId = "learn",
        category = pkg.manifest.domainTags.firstOrNull() ?: "clx",
        prompt = "Recall the cue at $label",
        answer = note.text
    )
    val nowMs = System.currentTimeMillis()
    updateState(rescheduleAlarms = false) { s ->
        val currLib = ClxLearningEngine.sanitizeLibrary(s.clxLibrary)
        val prog = currLib.progressByPackage[packageId] ?: return@updateState s
        s.copy(
            clxLibrary = currLib.copy(
                progressByPackage = currLib.progressByPackage + (
                    packageId to prog.copy(
                        timestampNotes = prog.timestampNotes.map {
                            if (it.id == noteId) it.copy(promotedToRecallId = label) else it
                        },
                        updatedAtMs = nowMs
                    )
                ),
                updatedAtMs = nowMs
            )
        )
    }
    return true
}

fun SanctuaryViewModel.submitClxExercise(
    packageId: String,
    exerciseId: String,
    chosenIndex: Int?
) {
    if (isClxVaultLocked()) return
    val nowMs = System.currentTimeMillis()
    updateState(rescheduleAlarms = false) { s ->
        val lib = ClxLearningEngine.sanitizeLibrary(s.clxLibrary)
        val pkg = lib.packages[packageId] ?: return@updateState s
        val unit = ClxLearningEngine.listUnits(pkg).firstOrNull { it.exercise.id == exerciseId }
        val passed = if (unit?.exercise?.correctIndex != null) {
            chosenIndex == unit.exercise.correctIndex
        } else {
            true
        }
        val prog = lib.progressByPackage[packageId] ?: ClxPackageProgress(updatedAtMs = nowMs)
        s.copy(
            clxLibrary = lib.copy(
                progressByPackage = lib.progressByPackage + (
                    packageId to prog.copy(
                        exerciseResults = prog.exerciseResults + (
                            exerciseId to ClxExerciseResult(
                                passed = passed,
                                chosenIndex = chosenIndex,
                                updatedAtMs = nowMs
                            )
                        ),
                        updatedAtMs = nowMs
                    )
                ),
                updatedAtMs = nowMs
            )
        )
    }
    showToast("Exercise check saved")
}
