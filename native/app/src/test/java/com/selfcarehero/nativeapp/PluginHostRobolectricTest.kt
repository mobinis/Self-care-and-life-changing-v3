package com.selfcarehero.nativeapp

import androidx.lifecycle.SavedStateHandle
import androidx.test.core.app.ApplicationProvider
import com.selfcarehero.nativeapp.plugins.IsolatedPluginStore
import com.selfcarehero.nativeapp.plugins.PluginCapability
import com.selfcarehero.nativeapp.plugins.PluginContextPackGenerator
import com.selfcarehero.nativeapp.plugins.PluginImporter
import com.selfcarehero.nativeapp.plugins.PluginLifecycleState
import com.selfcarehero.nativeapp.ui.SanctuaryViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PluginHostRobolectricTest {

    // 18. Process recreation test via Robolectric SanctuaryViewModel + SavedStateHandle + disk store
    @Test
    fun `18 process recreation restores selected plugin, registry, and committed records across ViewModel instances`() {
        val app = ApplicationProvider.getApplicationContext<SelfCareHeroApp>()
        val store = IsolatedPluginStore(app.filesDir)
        val entries = PluginContextPackGenerator.buildDailyCalmCheckinPackageEntries()
        val (_, rep) = store.stageAndValidatePackage(entries, nowEpochMs = 1_765_000_000_000L)
        assertTrue(rep.valid)

        val caps = listOf(
            PluginCapability.PLUGIN_METADATA.id,
            PluginCapability.PLUGIN_STORAGE.id,
            PluginCapability.PLUGIN_THEME_TOKENS.id,
            PluginCapability.PLUGIN_LOCAL_COMPUTATION.id
        )
        val activated = store.activateStagedPlugin(
            pluginId = "org.cairn.daily-calm-checkin",
            stagedVersion = "1.0.0",
            stagedVersionCode = 1,
            approvedCapabilities = caps,
            enableImmediately = true,
            nowEpochMs = 1_765_000_000_000L
        ).getOrThrow()

        // Run first ViewModel instance and write a record via ViewModel
        val savedHandle1 = SavedStateHandle()
        val vm1 = SanctuaryViewModel(app, savedHandle1)
        vm1.openPluginRunner(activated.pluginId)
        vm1.executePluginNodeAction(
            pluginId = activated.pluginId,
            nodeId = "form_checkin",
            formInputs = mapOf("state" to "calm", "note" to "Survived process death"),
            confirmed = true,
            cancelled = false
        )

        // Wait briefly for IO coroutine flush on Robolectric background executor
        val deadline = System.currentTimeMillis() + 5_000L
        var savedCount = 0
        while (System.currentTimeMillis() < deadline) {
            savedCount = store.loadInstanceState(activated.pluginId, activated.installationId)
                .records["checkins"]?.size ?: 0
            if (savedCount >= 1) break
            Thread.sleep(50)
        }
        assertEquals(1, savedCount)

        // Simulate OS process death: construct fresh SavedStateHandle preserving saved keys + new SanctuaryViewModel
        val restoredHandle = SavedStateHandle(mapOf("selectedPluginId" to savedHandle1.get<String>("selectedPluginId")))
        val vm2 = SanctuaryViewModel(app, restoredHandle)
        val loadDeadline = System.currentTimeMillis() + 5_000L
        while (System.currentTimeMillis() < loadDeadline) {
            if (vm2.activePluginRender.value != null &&
                !vm2.activePluginRender.value?.recordCollections?.get("checkins").isNullOrEmpty()
            ) {
                break
            }
            Thread.sleep(50)
        }

        assertEquals(activated.pluginId, vm2.selectedPluginId.value)
        assertTrue(vm2.todayPluginSlotItems.value.isEmpty())
        val rendered = vm2.activePluginRender.value
        assertNotNull(rendered)
        assertTrue(rendered!!.ok)
        val restoredRecords = rendered.recordCollections["checkins"].orEmpty()
        assertEquals(1, restoredRecords.size)
        assertEquals("Survived process death", restoredRecords.first().fields["note"])
    }

    // 25. Host remains usable after plugin failure
    @Test
    fun `25 host workspace and ViewModel remain responsive and intact after malformed or quarantined plugin failure`() {
        val app = ApplicationProvider.getApplicationContext<SelfCareHeroApp>()
        val vm = SanctuaryViewModel(app, SavedStateHandle())

        // Attempt importing a corrupted ZIP byte payload
        val corruptZip = "NOT_A_VALID_ZIP_ARCHIVE".toByteArray()
        val (badRec, badRep) = PluginImporter.importZipIntoStore(vm.pluginStore, corruptZip, vm.hostCompatibilityProfile)
        assertEquals(null, badRec)
        assertFalse(badRep.valid)

        // Install a valid plugin, then tamper its files on disk to trigger quarantine
        val entries = PluginContextPackGenerator.buildDailyCalmCheckinPackageEntries()
        val (_, validRep) = vm.pluginStore.stageAndValidatePackage(entries)
        assertTrue(validRep.valid)
        val activated = vm.pluginStore.activateStagedPlugin(
            pluginId = "org.cairn.daily-calm-checkin",
            stagedVersion = "1.0.0",
            stagedVersionCode = 1,
            approvedCapabilities = validRep.manifest!!.requestedCapabilities
        ).getOrThrow()
        File(
            app.filesDir,
            "cairn_plugins_v1/packages/${activated.pluginId}/${activated.activeVersion}_${activated.activeVersionCode}/document.json"
        ).writeText("{corrupt_tamper")

        // Trigger quarantined action via ViewModel — must NOT throw or crash host
        vm.openPluginRunner(activated.pluginId)
        vm.executePluginNodeAction(
            pluginId = activated.pluginId,
            nodeId = "form_checkin",
            formInputs = mapOf("state" to "calm", "note" to "Should quarantine cleanly")
        )
        val deadline = System.currentTimeMillis() + 5_000L
        while (System.currentTimeMillis() < deadline) {
            val st = vm.pluginRegistry.value.firstOrNull { it.pluginId == activated.pluginId }?.lifecycleState
            if (st == PluginLifecycleState.QUARANTINED.id) break
            Thread.sleep(50)
        }
        assertEquals(
            PluginLifecycleState.QUARANTINED.id,
            vm.pluginRegistry.value.firstOrNull { it.pluginId == activated.pluginId }?.lifecycleState
        )

        // Verify host ViewModel core operations still succeed without interference
        vm.showToast("Host healthy")
        assertEquals("Host healthy", vm.toastMessage.value)
        assertNotNull(vm.appState.value)
        vm.startNewEditorDraft()
        assertTrue(vm.pluginEditorSession.value.draft.pluginId.startsWith("org.cairn.custom.addon."))
    }
}
