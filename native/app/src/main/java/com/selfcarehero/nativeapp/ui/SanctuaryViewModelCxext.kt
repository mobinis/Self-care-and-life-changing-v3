package com.selfcarehero.nativeapp.ui

import com.selfcarehero.nativeapp.data.VaultLoadState
import com.selfcarehero.nativeapp.domain.CxextPlatformEngine

private fun SanctuaryViewModel.isCxextVaultLocked(): Boolean {
    if (vaultLoadState.value is VaultLoadState.LockedOrCorrupt) {
        showToast("Vault is locked or unreadable — unlock before modifying extensions.")
        return true
    }
    return false
}

fun SanctuaryViewModel.selectCxextExtension(extensionId: String) {
    if (isCxextVaultLocked()) return
    val nowMs = System.currentTimeMillis()
    updateState(rescheduleAlarms = false) { s ->
        val plat = CxextPlatformEngine.sanitizeState(s.cxextState)
        if (!plat.extensions.containsKey(extensionId)) return@updateState s
        s.copy(cxextState = plat.copy(activeExtensionId = extensionId, updatedAtMs = nowMs))
    }
}

fun SanctuaryViewModel.installCxextTemplate(templateId: String) {
    if (isCxextVaultLocked()) return
    val tpl = CxextPlatformEngine.TEMPLATES.firstOrNull { it.id == templateId } ?: return
    val nowMs = System.currentTimeMillis()
    updateState(rescheduleAlarms = false) { s ->
        val plat = CxextPlatformEngine.sanitizeState(s.cxextState)
        val customId = "${tpl.id}.${plat.extensions.size + 1}"
        val inst = CxextPlatformEngine.instantiate(
            tpl.copy(id = customId, provenance = "USER_CREATED"),
            nowMs
        )
        s.copy(
            cxextState = plat.copy(
                extensions = plat.extensions + (customId to inst),
                activeExtensionId = customId,
                updatedAtMs = nowMs
            )
        )
    }
    showToast("Created '${tpl.name}' extension")
}

fun SanctuaryViewModel.runCxextRule(extensionId: String, ruleId: String) {
    if (isCxextVaultLocked()) return
    val nowMs = System.currentTimeMillis()
    var message: String? = null
    updateState(rescheduleAlarms = false) { s ->
        val plat = CxextPlatformEngine.sanitizeState(s.cxextState)
        val ext = plat.extensions[extensionId] ?: return@updateState s
        val outcome = CxextPlatformEngine.evaluateRule(ext, ruleId, nowMs)
        message = when {
            !outcome.ok -> outcome.error
            outcome.emittedEvidence != null -> "Evidence: ${outcome.emittedEvidence}"
            else -> null
        }
        s.copy(
            cxextState = plat.copy(
                extensions = plat.extensions + (extensionId to outcome.nextExtension),
                updatedAtMs = nowMs
            )
        )
    }
    message?.let { showToast(it) }
}

fun SanctuaryViewModel.resetCxextExtension(extensionId: String) {
    if (isCxextVaultLocked()) return
    val nowMs = System.currentTimeMillis()
    updateState(rescheduleAlarms = false) { s ->
        val plat = CxextPlatformEngine.sanitizeState(s.cxextState)
        val ext = plat.extensions[extensionId] ?: return@updateState s
        val reset = CxextPlatformEngine.instantiate(ext.manifest, nowMs)
        s.copy(
            cxextState = plat.copy(
                extensions = plat.extensions + (extensionId to reset),
                updatedAtMs = nowMs
            )
        )
    }
    showToast("Reset extension state & cleared quarantine")
}
