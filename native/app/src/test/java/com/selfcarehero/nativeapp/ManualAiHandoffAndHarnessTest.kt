package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.domain.ActionRiskTier
import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.CloudAiHubSessionState
import com.selfcarehero.nativeapp.domain.CloudChatMessage
import com.selfcarehero.nativeapp.domain.CloudContextSharePolicy
import com.selfcarehero.nativeapp.domain.ConnectedGoal
import com.selfcarehero.nativeapp.domain.JournalEntry
import com.selfcarehero.nativeapp.domain.ManualAiContextSelection
import com.selfcarehero.nativeapp.domain.ManualAiHandoffEngine
import com.selfcarehero.nativeapp.domain.ManualAiHandoffSessionState
import com.selfcarehero.nativeapp.domain.ManualAiIntent
import com.selfcarehero.nativeapp.domain.NodeItem
import com.selfcarehero.nativeapp.domain.TimeBlockTask
import com.selfcarehero.nativeapp.plugins.PluginWorkspaceV2Json
import com.selfcarehero.nativeapp.plugins.PluginWorkspaceV2Package
import com.selfcarehero.nativeapp.plugins.PluginWorkspaceV2Templates
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ManualAiHandoffAndHarnessTest {

    private fun syntheticAppState(): AppState = AppState(
        connectedGoals = listOf(
            ConnectedGoal(id = "goal_1", title = "Finish Systems Course", priority = "high", status = "active")
        ),
        timeBlocks = listOf(
            TimeBlockTask(
                id = "tb_1",
                title = "Morning Deep Work",
                date = "2026-12-16",
                scheduledTime = "09:00",
                estimatedDurationMinutes = 60
            )
        ),
        nodes = listOf(
            NodeItem(id = "hab_1", n = "Read 20 pages", nature = "habit")
        ),
        jr = listOf(
            JournalEntry(id = "jr_private_1", d = "2026-12-16", m = 3, t = "PRIVATE_DIARY_SECRET_TOKEN_XYZ"),
            JournalEntry(id = "jr_private_2", d = "2026-12-15", m = 4, t = "SECOND_PRIVATE_ENTRY_ABC")
        )
    )

    @Test
    fun legacyCloudSessionMigrationPreservesMessagesDraftAndCustomRedactions() {
        val legacy = CloudAiHubSessionState(
            draftPrompt = "Plan my study sprint",
            contextPolicy = CloudContextSharePolicy(
                includeGoalsAndRoadmap = true,
                customRedactions = listOf("ProjectFalcon")
            ),
            messages = listOf(
                CloudChatMessage(id = "m1", role = "user", text = "Help me plan", timestamp = 1000L, providerId = "google_gemini"),
                CloudChatMessage(id = "m2", role = "assistant", text = "Start with 30m block", timestamp = 2000L, providerId = "google_gemini")
            )
        )
        val migrated = ManualAiHandoffEngine.migrateFromLegacyCloudSession(legacy)
        assertTrue(migrated.legacyMigrated)
        assertEquals("Plan my study sprint", migrated.draftGoal)
        assertEquals(2, migrated.threadEntries.size)
        assertTrue(migrated.threadEntries.all { it.migratedFromLegacy })
        assertTrue(migrated.contextSelection.includeGoals)
        assertTrue("ProjectFalcon" in migrated.contextSelection.customRedactions)
    }

    @Test
    fun privacyBriefExcludesPrivateJournalsByDefault_redactsSecrets_andAllowsExplicitOptIn() {
        val state = syntheticAppState()
        val defaultBrief = ManualAiHandoffEngine.buildPrivacyFilteredBrief(
            state = state,
            intent = ManualAiIntent.TURN_GOAL_INTO_PLAN,
            userGoal = "Help me with ProjectSecret email test@example.com key sk-proj-1234567890abcdef1234",
            selection = ManualAiContextSelection(
                includeTodaySummary = true,
                includeGoals = true,
                customRedactions = listOf("ProjectSecret")
            ),
            todayIso = "2026-12-16"
        )
        // Private journal text NEVER appears by default
        assertFalse(defaultBrief.fullBriefText.contains("PRIVATE_DIARY_SECRET_TOKEN_XYZ"))
        assertFalse(defaultBrief.fullBriefText.contains("SECOND_PRIVATE_ENTRY_ABC"))
        // Secrets and custom redactions are scrubbed
        assertFalse(defaultBrief.fullBriefText.contains("test@example.com"))
        assertFalse(defaultBrief.fullBriefText.contains("sk-proj-1234567890abcdef1234"))
        assertFalse(defaultBrief.fullBriefText.contains("ProjectSecret"))
        assertTrue(defaultBrief.totalRedactedCount >= 3)
        // Honest manual-handoff disclosure is present
        assertTrue(defaultBrief.fullBriefText.contains("You do NOT have automatic tool access"))

        // Explicit single-entry opt-in includes ONLY the selected entry
        val optInBrief = ManualAiHandoffEngine.buildPrivacyFilteredBrief(
            state = state,
            intent = ManualAiIntent.REFLECT_AND_RECOVER,
            userGoal = "Reflect on my selected note",
            selection = ManualAiContextSelection(selectedJournalEntryIds = listOf("jr_private_1")),
            todayIso = "2026-12-16"
        )
        assertTrue(optInBrief.fullBriefText.contains("PRIVATE_DIARY_SECRET_TOKEN_XYZ"))
        assertFalse(optInBrief.fullBriefText.contains("SECOND_PRIVATE_ENTRY_ABC"))
    }

    @Test
    fun malformedAndAdversarialRepliesAreRejectedWithRepairPromptAndZeroMutation() {
        val state = syntheticAppState()

        val emptyRes = ManualAiHandoffEngine.parseAndValidateAiReply("   ", state)
        assertFalse(emptyRes.ok)
        assertNotNull(emptyRes.repairPrompt)

        val brokenJson = ManualAiHandoffEngine.parseAndValidateAiReply("```json\n{ \"cairn_action_plan\": { \"actions\": [ \n```", state)
        assertFalse(brokenJson.ok)
        assertTrue(brokenJson.proposals.isEmpty())
        assertNotNull(brokenJson.repairPrompt)

        val adversarial = ManualAiHandoffEngine.parseAndValidateAiReply(
            "```json\n{\"cairn_action_plan\":{\"actions\":[{\"type\":\"create_goal\",\"params\":{\"title\":\"<script>alert(1)</script>\"}}]}}\n```",
            state
        )
        assertFalse(adversarial.ok)
        assertTrue(adversarial.errors.first().contains("Blocked unsafe", ignoreCase = true))

        val unknownTarget = ManualAiHandoffEngine.parseAndValidateAiReply(
            "```json\n{\"cairn_action_plan\":{\"actions\":[{\"type\":\"update_goal\",\"params\":{\"goalId\":\"missing_goal\",\"title\":\"New\"}}]}}\n```",
            state
        )
        assertFalse(unknownTarget.ok)
    }

    @Test
    fun preApprovalPolicyAllowsLowRiskOnlyAndBlocksConsequentialOrSensitive() {
        val session = ManualAiHandoffSessionState()
        val (p1, err1) = ManualAiHandoffEngine.toggleLowRiskPreApproval(session.preApprovalPolicy, "create_timeblock")
        assertNull(err1)
        assertTrue("create_timeblock" in p1.preApprovedLowRiskActionTypes)

        val (p2, err2) = ManualAiHandoffEngine.toggleLowRiskPreApproval(p1, "update_goal")
        assertNotNull(err2)
        assertFalse("update_goal" in p2.preApprovedLowRiskActionTypes)

        val (p3, err3) = ManualAiHandoffEngine.toggleLowRiskPreApproval(p1, "propose_plugin_workspace")
        assertNotNull(err3)
        assertFalse("propose_plugin_workspace" in p3.preApprovedLowRiskActionTypes)
    }

    @Test
    fun extensibleHarnessExecutesApprovedActionsLogsHistoryAndGenuinelyUndoesChanges() {
        val initialState = syntheticAppState()
        val pluginPkgJson = PluginWorkspaceV2Json.json.encodeToString(
            PluginWorkspaceV2Package.serializer(),
            PluginWorkspaceV2Templates.blankWorkspace()
        )
        val rawReply = """
            Here is your structured Cairn plan.
            ```json
            {
              "cairn_action_plan": {
                "schemaVersion": 2,
                "summary": "Create study time block, update goal, add soft reminder, and draft a plugin.",
                "actions": [
                  {
                    "type": "create_timeblock",
                    "title": "Evening Review",
                    "params": { "title": "Evening Review", "date": "2026-12-16", "startTime": "18:00", "durationMinutes": "45", "category": "deep-work" }
                  },
                  {
                    "type": "update_goal",
                    "title": "Bump Goal Progress",
                    "params": { "goalId": "goal_1", "progressPercent": "40" }
                  },
                  {
                    "type": "create_non_alarm_reminder",
                    "title": "Gentle Water Cue",
                    "params": { "title": "Drink Water", "timeHm": "15:30" }
                  },
                  {
                    "type": "save_insight_note",
                    "title": "Morning Focus Pattern",
                    "params": { "title": "Morning Focus Pattern", "body": "You complete 80% more blocks before noon." }
                  },
                  {
                    "type": "propose_plugin_workspace",
                    "title": "Study Tracker Draft",
                    "params": { "pluginPackage": $pluginPkgJson }
                  }
                ]
              }
            }
            ```
        """.trimIndent()

        val parsed = ManualAiHandoffEngine.parseAndValidateAiReply(rawReply, initialState, todayIso = "2026-12-16", nowMs = 5000L)
        assertTrue("Expected valid plan, got errors: ${parsed.errors}", parsed.ok)
        assertEquals(5, parsed.proposals.size)
        assertEquals(ActionRiskTier.LOW_RISK.id, parsed.proposals[0].riskTier)
        assertEquals(ActionRiskTier.CONSEQUENTIAL.id, parsed.proposals[1].riskTier)
        assertEquals(ActionRiskTier.SENSITIVE.id, parsed.proposals[4].riskTier)

        var state = initialState
        var session = ManualAiHandoffSessionState(proposals = parsed.proposals)

        // 1. Apply create_timeblock -> verify added -> undo -> verify removed
        val tbRes = ManualAiHandoffEngine.executeApprovedAction(parsed.proposals[0].id, state, session, todayIso = "2026-12-16", nowMs = 6000L)
        assertTrue(tbRes.ok)
        assertEquals(initialState.timeBlocks.orEmpty().size + 1, tbRes.nextAppState.timeBlocks.orEmpty().size)
        val tbHistId = tbRes.nextSession.actionHistory.first().id
        val tbUndo = ManualAiHandoffEngine.undoActionEntry(tbHistId, tbRes.nextAppState, tbRes.nextSession, nowMs = 6100L)
        assertTrue(tbUndo.ok)
        assertEquals(initialState.timeBlocks.orEmpty().size, tbUndo.nextAppState.timeBlocks.orEmpty().size)

        // 2. Apply update_goal -> verify 40% -> undo -> verify back to 0%
        state = tbUndo.nextAppState
        session = tbUndo.nextSession
        val gRes = ManualAiHandoffEngine.executeApprovedAction(parsed.proposals[1].id, state, session, todayIso = "2026-12-16", nowMs = 7000L)
        assertTrue(gRes.ok)
        assertEquals(40, gRes.nextAppState.connectedGoals.orEmpty().first { it.id == "goal_1" }.progressPercent)
        val gUndo = ManualAiHandoffEngine.undoActionEntry(gRes.nextSession.actionHistory.first().id, gRes.nextAppState, gRes.nextSession, nowMs = 7100L)
        assertTrue(gUndo.ok)
        assertEquals(0, gUndo.nextAppState.connectedGoals.orEmpty().first { it.id == "goal_1" }.progressPercent)

        // 3. Apply non-alarm reminder -> strictly normal mode (never touches phone alarms)
        val remRes = ManualAiHandoffEngine.executeApprovedAction(parsed.proposals[2].id, gUndo.nextAppState, gUndo.nextSession, todayIso = "2026-12-16", nowMs = 8000L)
        assertTrue(remRes.ok)
        assertEquals("normal", remRes.nextAppState.rm.last().deliveryMode)

        // 4. Reject insight note -> recorded in history as rejected
        val afterReject = ManualAiHandoffEngine.rejectProposal(parsed.proposals[3].id, remRes.nextSession, nowMs = 8500L)
        assertEquals("rejected", afterReject.actionHistory.first().outcome)

        // 5. Approve plugin draft -> returns validated handoff draft without mutating AppState or silently installing
        val plugRes = ManualAiHandoffEngine.executeApprovedAction(parsed.proposals[4].id, remRes.nextAppState, afterReject, todayIso = "2026-12-16", nowMs = 9000L)
        assertTrue(plugRes.ok)
        assertNotNull(plugRes.handoffPluginDraft)
        assertEquals(remRes.nextAppState, plugRes.nextAppState)
    }
}
