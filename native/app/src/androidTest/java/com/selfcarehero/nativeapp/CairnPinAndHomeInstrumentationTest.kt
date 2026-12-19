package com.selfcarehero.nativeapp

import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.selfcarehero.nativeapp.domain.PinSecurity
import com.selfcarehero.nativeapp.ui.components.CairnEmptyState
import com.selfcarehero.nativeapp.ui.components.CairnPrimaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSearchField
import com.selfcarehero.nativeapp.ui.components.PinLockGateScreen
import com.selfcarehero.nativeapp.ui.theme.SelfCareHeroNativeTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CairnPinAndHomeInstrumentationTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun pinLockGateUnlocksWithValidPinOnDeviceSurface() {
        val hash = PinSecurity.hashPin("7319")
        var unlocked = false

        composeRule.setContent {
            SelfCareHeroNativeTheme(isDarkMode = false) {
                PinLockGateScreen(
                    title = "Cairn Sanctuary Lock",
                    storedHash = hash,
                    onUnlocked = { unlocked = true }
                )
            }
        }

        composeRule.onNodeWithText("Cairn Sanctuary Lock").assertIsDisplayed()
        listOf("7", "3", "1", "9").forEach { d ->
            composeRule.onNodeWithText(d).performClick()
        }
        composeRule.waitUntil(timeoutMillis = 5_000L) { unlocked }
        assertTrue(unlocked)
    }

    @Test
    fun emptyStateAndSearchFieldMeetAccessibilityAndInteractionContractsInDarkMode() {
        var clicked = false
        var latestQuery = ""

        composeRule.setContent {
            var query by remember { mutableStateOf("") }
            SelfCareHeroNativeTheme(isDarkMode = true) {
                androidx.compose.foundation.layout.Column {
                    CairnEmptyState(
                        title = "Quiet Desk",
                        message = "Add a calm intention to get started.",
                        action = {
                            CairnPrimaryButton(onClick = { clicked = true }) {
                                Text("Add Intention")
                            }
                        }
                    )
                    CairnSearchField(
                        query = query,
                        onQueryChange = {
                            query = it
                            latestQuery = it
                        },
                        placeholder = "Filter notes"
                    )
                }
            }
        }

        composeRule.onNode(isHeading()).assertTextEquals("Quiet Desk")
        composeRule.onNodeWithText("Add Intention").performClick()
        assertTrue(clicked)

        composeRule.onNodeWithText("Filter notes").performTextInput("horizon")
        composeRule.waitForIdle()
        assertEquals("horizon", latestQuery)
        composeRule.onNodeWithContentDescription("Clear search").assertIsDisplayed()
    }
}
