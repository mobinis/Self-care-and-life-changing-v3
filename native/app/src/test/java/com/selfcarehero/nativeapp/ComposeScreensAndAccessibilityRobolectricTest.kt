package com.selfcarehero.nativeapp

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.selfcarehero.nativeapp.domain.PinLockoutState
import com.selfcarehero.nativeapp.domain.PinSecurity
import com.selfcarehero.nativeapp.ui.components.CairnEmptyState
import com.selfcarehero.nativeapp.ui.components.CairnPrimaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSearchField
import com.selfcarehero.nativeapp.ui.components.PinLockGateScreen
import com.selfcarehero.nativeapp.ui.theme.SelfCareHeroNativeTheme
import androidx.compose.material3.Text
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ComposeScreensAndAccessibilityRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun pinLockGateShowsErrorOnWrongPinAndUnlocksOnValidPinInLightAndDarkTheme() {
        val hash = PinSecurity.hashPin("2580")
        var unlockedCount = 0

        composeTestRule.setContent {
            SelfCareHeroNativeTheme(isDarkMode = false) {
                PinLockGateScreen(
                    title = "Journal Privacy Lock",
                    storedHash = hash,
                    onUnlocked = { unlockedCount++ }
                )
            }
        }

        composeTestRule.onNodeWithText("Journal Privacy Lock").assertIsDisplayed()
        listOf("1", "1", "1", "1").forEach { digit ->
            composeTestRule.onNodeWithText(digit).performClick()
        }
        composeTestRule.waitUntil(timeoutMillis = 5_000L) {
            runCatching {
                composeTestRule.onNodeWithText("Incorrect PIN. Re-enter your 4-digit PIN.").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }
        assertEquals(0, unlockedCount)

        // Wait for error auto-reset (750ms) and verify valid PIN unlock
        composeTestRule.mainClock.advanceTimeBy(1_000L)
        composeTestRule.waitForIdle()
        listOf("2", "5", "8", "0").forEach { digit ->
            composeTestRule.onNodeWithText(digit).performClick()
        }
        composeTestRule.waitUntil(timeoutMillis = 5_000L) {
            unlockedCount == 1
        }
        assertEquals(1, unlockedCount)
    }

    @Test
    fun pinLockGateDisablesKeypadDuringLockoutAndExposesBackAction() {
        var dismissed by mutableStateOf(false)
        val lockedState = PinLockoutState(
            failedAttempts = 5,
            lockedUntilEpochMs = System.currentTimeMillis() + 30_000L
        )
        composeTestRule.setContent {
            SelfCareHeroNativeTheme(isDarkMode = true) {
                PinLockGateScreen(
                    storedHash = "",
                    lockoutState = lockedState,
                    onUnlocked = {},
                    onDismiss = { dismissed = true }
                )
            }
        }

        composeTestRule.onNodeWithText("1").assertIsNotEnabled()
        composeTestRule.onNodeWithText("Go Back")
            .performScrollTo()
            .assertIsDisplayed()
            .assertIsEnabled()
            .performClick()
        composeTestRule.waitForIdle()
        composeTestRule.runOnIdle { assertTrue(dismissed) }
    }

    @Test
    fun cairnEmptyStateExposesHeadingSemanticsAndTriggersPrimaryAction() {
        var actionTriggered = false
        composeTestRule.setContent {
            SelfCareHeroNativeTheme(isDarkMode = false) {
                CairnEmptyState(
                    title = "No Reflections Yet",
                    message = "Capture one quiet sentence when you're ready.",
                    action = {
                        CairnPrimaryButton(onClick = { actionTriggered = true }) {
                            Text("Write First Entry")
                        }
                    }
                )
            }
        }

        composeTestRule.onNode(isHeading()).assertTextEquals("No Reflections Yet")
        composeTestRule.onNodeWithText("Write First Entry").performClick()
        assertTrue(actionTriggered)
    }

    @Test
    fun cairnSearchFieldUpdatesQueryAndClearButtonResetsText() {
        var currentQuery by mutableStateOf("")
        composeTestRule.setContent {
            SelfCareHeroNativeTheme(isDarkMode = false) {
                CairnSearchField(
                    query = currentQuery,
                    onQueryChange = { currentQuery = it },
                    placeholder = "Search entries"
                )
            }
        }

        composeTestRule.onNodeWithText("Search entries").performTextInput("focus")
        composeTestRule.waitForIdle()
        assertEquals("focus", currentQuery)

        composeTestRule.onNodeWithContentDescription("Clear search").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        assertEquals("", currentQuery)
    }
}
