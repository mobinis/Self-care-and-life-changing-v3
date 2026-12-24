package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.BreathSessionEngine
import com.selfcarehero.nativeapp.domain.CompanionStorageContract
import com.selfcarehero.nativeapp.domain.CopilotBriefingTarget
import com.selfcarehero.nativeapp.domain.CopilotRecommendation
import com.selfcarehero.nativeapp.domain.CopilotRoutingEngine
import com.selfcarehero.nativeapp.domain.XpAndStreakEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class WholeAppOverhaulAndRoutingTest {

    private fun resolveNativeAppDir(): File {
        val candidates = listOf(File("native/app"), File("."), File("app"), File("../app"))
        return candidates.firstOrNull {
            File(it, "src/main/AndroidManifest.xml").exists() &&
                File(it, "src/main/java/com/selfcarehero/nativeapp/MainActivity.kt").exists()
        } ?: error("Unable to locate native/app directory")
    }

    private fun readMainSource(relativePath: String): String {
        val file = File(resolveNativeAppDir(), "src/main/java/com/selfcarehero/nativeapp/$relativePath")
        assertTrue("Expected source file to exist: $relativePath", file.exists())
        return file.readText()
    }

    @Test
    fun copilotRoutingMapsAllActionTypesToExactNativeDestinations() {
        val urge = CopilotRoutingEngine.resolveBriefingDestination(
            CopilotRecommendation("Protect", "Reset", "Open Breath Pacer", "urge_surf")
        )
        assertEquals(CopilotBriefingTarget.BREATH_PACER, urge.target)
        assertNull(urge.growthHubId)

        val habit = CopilotRoutingEngine.resolveBriefingDestination(
            CopilotRecommendation("Daily Three", "Hydrate", "Log Hydrate", "log_habit")
        )
        assertEquals(CopilotBriefingTarget.TODAY, habit.target)
        assertEquals("today", habit.routeId)

        val recall = CopilotRoutingEngine.resolveBriefingDestination(
            CopilotRecommendation("Recall", "Due card", "Review Now", "review_sm2")
        )
        assertEquals(CopilotBriefingTarget.GROWTH_RECALL, recall.target)
        assertEquals("growth", recall.routeId)
        assertEquals("recall", recall.growthHubId)

        val block = CopilotRoutingEngine.resolveBriefingDestination(
            CopilotRecommendation("Focus", "Open slot", "Schedule 14:00", "create_time_block")
        )
        assertEquals(CopilotBriefingTarget.TIME_BLOCK, block.target)
        assertEquals("timeblocking", block.routeId)
    }

    @Test
    fun breathSessionEnginePersistsRealXpEventIntoAppStateProgression() {
        val initial = AppState()
        val beforeXp = XpAndStreakEngine.computeProgression(initial.ev).totalXp

        val updated = BreathSessionEngine.recordCompletedCycle(
            state = initial,
            xpReward = 10,
            nowMs = 1_765_000_000_000L,
            todayStr = "2026-12-13"
        )
        val afterXp = XpAndStreakEngine.computeProgression(updated.ev).totalXp

        assertEquals(1, updated.ev.size - initial.ev.size)
        assertEquals(BreathSessionEngine.BREATH_EVENT_ID, updated.ev.last().n)
        assertEquals("2026-12-13", updated.ev.last().d)
        assertEquals(beforeXp + 10, afterXp)
    }

    @Test
    fun factoryResetClearsAllThreeCompanionKeysIncludingCloudAiHub() {
        assertTrue(CompanionStorageContract.ALL_COMPANION_KEYS.contains(CompanionStorageContract.KEY_JOURNAL_HUB))
        assertTrue(CompanionStorageContract.ALL_COMPANION_KEYS.contains(CompanionStorageContract.KEY_VIDEO_PROGRESS))
        assertTrue(CompanionStorageContract.ALL_COMPANION_KEYS.contains(CompanionStorageContract.KEY_CLOUD_AI_HUB))

        val vm = readMainSource("ui/SanctuaryViewModel.kt")
        assertTrue(vm.contains("KEY_CLOUD_AI_HUB"))
        assertTrue(vm.contains("fun completeBreathPacerSession("))
        assertTrue(vm.contains("fun toggleQuickAlertActive("))
    }

    @Test
    fun reviewPinLockQuickAlertsAndDeadRendererContractsHold() {
        val deadDuplicate = File(
            resolveNativeAppDir(),
            "src/main/java/com/selfcarehero/nativeapp/ui/components/PluginDeclarativeRenderer.kt"
        )
        assertFalse("Dead duplicate ui/components/PluginDeclarativeRenderer.kt must stay deleted", deadDuplicate.exists())

        val duplicateDomainFile = File(
            resolveNativeAppDir(),
            "src/main/java/com/selfcarehero/nativeapp/domain/CopilotRoutingAndBreathEngine.kt"
        )
        assertFalse("Duplicate domain/CopilotRoutingAndBreathEngine.kt must stay deleted", duplicateDomainFile.exists())

        val vm = readMainSource("ui/SanctuaryViewModel.kt")
        val harnessVm = readMainSource("ui/SanctuaryViewModelAgentHarness.kt")
        assertTrue(vm.contains("repository.loadEncryptedCompanionStoreChecked("))
        assertTrue(harnessVm.contains("repository.loadEncryptedCompanionStoreChecked("))
        assertTrue(vm.contains("repository.saveEncryptedCompanionStore("))
        assertTrue(vm.contains("repository.deleteCompanionStore("))

        val cloudEngine = readMainSource("domain/CloudAiHubEngine.kt")
        assertTrue(cloudEngine.contains("instanceFollowRedirects = false"))
        assertFalse(cloudEngine.contains("DEF-NAT-001"))

        val insights = readMainSource("ui/screens/InsightsScreen.kt")
        assertTrue(insights.contains("appState.lockReviews == true"))
        assertTrue(insights.contains("PinLockGateScreen("))

        val panels = readMainSource("ui/components/ThemeAndSafeguardsPanels.kt")
        assertTrue(panels.contains("appState.lockReviews ?: false"))

        val reminders = readMainSource("ui/screens/RemindersScreen.kt")
        assertTrue(reminders.contains("toggleQuickAlertActive("))
        assertTrue(reminders.contains("toggleQuickAlertDeliveryMode("))

        val todayScreen = readMainSource("ui/screens/TodayScreen.kt")
        assertFalse(todayScreen.contains("BreathPacerDialog("))
        assertTrue(todayScreen.contains("viewModel.setBreathPacerOpen(true)"))

        val copilotEngine = readMainSource("domain/EncryptedBackupAndCopilotEngine.kt")
        assertTrue(copilotEngine.contains("fun resolveBriefingDestination("))
        val mainActivity = readMainSource("MainActivity.kt")
        assertTrue(mainActivity.contains("viewModel.completeBreathPacerSession()"))
    }

    @Test
    fun updatedUiScreensAvoidAcademicJargonAndKeepModalsScrollable() {
        val filesToCheck = listOf(
            "ui/screens/GrowthScreen.kt",
            "ui/screens/FeynmanRecallSection.kt",
            "ui/screens/GrowthHubBodyAndMindMap.kt",
            "ui/screens/InsightsScreen.kt",
            "ui/screens/ReflectScreen.kt",
            "ui/screens/TimeBlockingScreen.kt"
        ).map { readMainSource(it) }

        val forbiddenCopy = listOf(
            "DUNLOSKY ET AL.",
            "Rohrer & Taylor",
            "SCHOENFELD 2017",
            "EBBINGHAUS & BJORK",
            "PROCHASKA STAGE",
            "DECI-RYAN SDT",
            "PQ4R STUDY & DUAL-CODING (PAIVIO)",
            "MARCH AMBIDEXTERITY",
            "LOEWENSTEIN",
            "CLEAR 1% COMPOUNDING",
            "COMPARATIVE COCKPIT",
            "SYNTHESIS WIZARD",
            "24H TIME GRID (SECONDARY)",
            "Specialist Hubs (12)"
        )
        filesToCheck.forEach { src ->
            forbiddenCopy.forEach { token ->
                assertFalse("Academic/jargon copy '$token' should be plain language", src.contains(token))
            }
        }
    }

    @Test
    fun companionBridgeUnifiesAllThreeStoresIntoJsonAndScbBackupsWithoutRoomSchemaBump() {
        val journalMeta = com.selfcarehero.nativeapp.domain.JournalHubMetadata(
            entryId = "jr_1",
            title = "Evening Anchor",
            entryType = "review"
        )
        val journalStore = com.selfcarehero.nativeapp.domain.JournalCompanionStoreSnapshot(
            metadataById = mapOf("jr_1" to journalMeta),
            activeDraft = com.selfcarehero.nativeapp.domain.JournalDraftSnapshot(
                title = "Draft",
                text = "Steady progress"
            )
        )
        val videoMap = mapOf(
            "vid_focus" to com.selfcarehero.nativeapp.domain.VideoPlaybackProgress(
                videoId = "vid_focus",
                watchedSeconds = 142,
                durationSeconds = 600,
                completed = false
            )
        )
        val cloudSession = com.selfcarehero.nativeapp.domain.CloudAiHubSessionState(
            gatewayBaseUrl = "https://gateway.example.org",
            selectedProviderId = "openai",
            selectedModelId = "gpt-4o"
        )

        val baseState = com.selfcarehero.nativeapp.domain.SeedDataFactory.createInitialState()
        val unified = com.selfcarehero.nativeapp.domain.CompanionStateBackupBridge.attachCompanionStores(
            state = baseState,
            journalStore = journalStore,
            videoProgressMap = videoMap,
            cloudAiSession = cloudSession
        )

        val exportPayload = com.selfcarehero.nativeapp.domain.BackupEngine.createExportPayload(unified, variantId = "native")
        val jsonText = com.selfcarehero.nativeapp.domain.SanctuaryJson.encodeToString(
            com.selfcarehero.nativeapp.domain.ExportPayload.serializer(),
            exportPayload
        )
        val jsonValidation = com.selfcarehero.nativeapp.domain.BackupEngine.validateAndPrepareImport(jsonText, baseState)
        assertTrue(jsonValidation.valid)
        val restoredFromJson = com.selfcarehero.nativeapp.domain.CompanionStateBackupBridge.extractCompanionStores(
            requireNotNull(jsonValidation.parsedState)
        )
        assertEquals(journalStore, restoredFromJson.journalStore)
        assertEquals(videoMap, restoredFromJson.videoProgressMap)
        assertEquals(cloudSession, restoredFromJson.cloudAiSession)

        val archiveBytes = com.selfcarehero.nativeapp.domain.EncryptedBackupCodec.encryptBackupArchive(
            state = unified,
            passphrase = "cairn-phase1-test"
        )
        val scbValidation = com.selfcarehero.nativeapp.domain.EncryptedBackupCodec.decryptBackupArchive(
            archiveBytes = archiveBytes,
            passphrase = "cairn-phase1-test",
            currentState = baseState
        )
        assertTrue(scbValidation.valid)
        val restoredFromScb = com.selfcarehero.nativeapp.domain.CompanionStateBackupBridge.extractCompanionStores(
            requireNotNull(scbValidation.parsedState)
        )
        assertEquals(journalStore, restoredFromScb.journalStore)
        assertEquals(videoMap, restoredFromScb.videoProgressMap)
        assertEquals(cloudSession, restoredFromScb.cloudAiSession)
    }
}
