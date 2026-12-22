package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.domain.AiGatewayEngine
import com.selfcarehero.nativeapp.domain.AiGatewayParseResult
import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.ClxLearningEngine
import com.selfcarehero.nativeapp.domain.ClxPackageProgress
import com.selfcarehero.nativeapp.domain.ClxTimestampNote
import com.selfcarehero.nativeapp.domain.ClxValidationResult
import com.selfcarehero.nativeapp.domain.CxextPlatformEngine
import com.selfcarehero.nativeapp.domain.JournalEntry
import com.selfcarehero.nativeapp.domain.MoneyPillarEngine
import com.selfcarehero.nativeapp.domain.PinSecurityAndBackupEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class V4CapabilitiesEngineTest {

    @Test
    fun clxStarterPacksAndValidationGuardsWork() {
        assertEquals(3, ClxLearningEngine.STARTER_PACKAGES.size)
        assertTrue(ClxLearningEngine.isSafeHttpsUrl("https://example.com/lesson"))
        assertFalse(ClxLearningEngine.isSafeHttpsUrl("javascript:alert(1)"))
        assertFalse(ClxLearningEngine.isSafeLocalRef("../../etc/passwd"))
        assertTrue(ClxLearningEngine.isSafeLocalRef("packs/boundaries/card.svg"))
        assertEquals("01:35", ClxLearningEngine.formatMmSs(95))
        assertEquals(135, ClxLearningEngine.parseTimestampSeconds("02:15"))

        val clean = ClxLearningEngine.STARTER_PACKAGES[0]
        val exported = ClxLearningEngine.exportPackageJson(clean, null, includePersonalArchive = false)
        assertTrue(ClxLearningEngine.validatePackageJson(exported) is ClxValidationResult.Valid)
    }

    @Test
    fun clxNonDestructiveReimportPreservesProgressAndSeparatesExports() {
        val lib = ClxLearningEngine.defaultLibraryState(1000L)
        val pkgId = ClxLearningEngine.STARTER_PACKAGES[0].manifest.packageId
        val orig = ClxLearningEngine.STARTER_PACKAGES[0]
        val prog = ClxPackageProgress(
            completedUnitIds = listOf("unit_bound_101"),
            timestampNotes = listOf(
                ClxTimestampNote(
                    id = "note_1",
                    packageId = pkgId,
                    unitId = "unit_bound_101",
                    seconds = 90,
                    text = "Pause urgency",
                    createdAtMs = 1000L
                )
            )
        )
        val pre = lib.copy(progressByPackage = lib.progressByPackage + (pkgId to prog))
        val updated = orig.copy(manifest = orig.manifest.copy(contentVersion = "1.1.0"))
        val (nextLib, diff) = ClxLearningEngine.applyNonDestructiveImport(pre, updated, 2000L)
        assertEquals("1.0.0", diff.previousVersion)
        assertEquals("1.1.0", diff.incomingVersion)
        assertEquals(1, diff.preservedProgressCount)
        assertEquals(1, diff.preservedNotesCount)

        val cleanJson = ClxLearningEngine.exportPackageJson(updated, nextLib.progressByPackage[pkgId], false)
        val personalJson = ClxLearningEngine.exportPackageJson(updated, nextLib.progressByPackage[pkgId], true)
        assertFalse(cleanJson.contains("Pause urgency"))
        assertTrue(personalJson.contains("Pause urgency"))
    }

    @Test
    fun cxextEnforcesDenylistQuotasAndAutoQuarantine() {
        assertEquals(5, CxextPlatformEngine.TEMPLATES.size)
        assertTrue(CxextPlatformEngine.isCapabilityDenied("journal.read"))
        assertTrue(CxextPlatformEngine.isCapabilityDenied("room.raw_sql"))
        assertFalse(CxextPlatformEngine.isCapabilityGrantable("network.raw_http"))
        assertTrue(CxextPlatformEngine.isCapabilityGrantable("vault.read_tagged:study"))

        val diff = CxextPlatformEngine.computePermissionDiff(
            requested = listOf("storage.extension_kv", "secrets.keystore", "plan.create_task"),
            existing = listOf("storage.extension_kv")
        )
        assertEquals(listOf("plan.create_task"), diff.added)
        assertEquals(listOf("secrets.keystore"), diff.denied)

        val ext = CxextPlatformEngine.instantiate(CxextPlatformEngine.TEMPLATES[0], 1000L)
        val ok = CxextPlatformEngine.evaluateRule(ext, "rule_inc", 2000L)
        assertTrue(ok.ok)
        assertEquals(1, ok.nextExtension.numericState["reps"])

        val err1 = CxextPlatformEngine.evaluateRule(ok.nextExtension, "bad_rule", 2001L)
        assertEquals("ACTIVE", err1.nextExtension.status)
        val err2 = CxextPlatformEngine.evaluateRule(err1.nextExtension, "bad_rule", 2002L)
        assertEquals("QUARANTINED", err2.nextExtension.status)
    }

    @Test
    fun aiGatewayExcludesSensitiveVaultByDefaultAndKeepsMalformedDraft() {
        val state = AppState(
            jr = listOf(JournalEntry(id = "j1", d = "2026-12-22", t = "Private secret reflection")),
            moneyPillar = MoneyPillarEngine.defaultState()
        )
        val scoped = AiGatewayEngine.buildScopedPayload(state, "RoleplayCommunicationScenario", "Help me reply", emptySet())
        assertTrue(scoped.includedIds.isEmpty())
        assertFalse(scoped.dataToBeSentPreview.contains("Private secret reflection"))

        val bad = AiGatewayEngine.parseDraftJson("RoleplayCommunicationScenario", "broken {{{", listOf("User Input"))
        assertTrue(bad is AiGatewayParseResult.Invalid)
        assertEquals("broken {{{", (bad as AiGatewayParseResult.Invalid).editableDraftText)

        val good = AiGatewayEngine.parseDraftJson(
            "RoleplayCommunicationScenario",
            """{"title":"Calm Reply","summary":"Hold boundary calmly."}""",
            listOf("User Input")
        )
        assertTrue(good is AiGatewayParseResult.Valid)
        val prop = (good as AiGatewayParseResult.Valid).proposal
        assertTrue(prop.disclaimer.contains("Not Medical/Clinical Advice"))
    }

    @Test
    fun legacyMigrationLeavesOptionalV4FieldsNull() {
        val migrated = PinSecurityAndBackupEngine.migrateToLatest(AppState())
        assertNull(migrated.clxLibrary)
        assertNull(migrated.cxextState)
        assertEquals(14, migrated.connectedDomains?.size)
    }
}
