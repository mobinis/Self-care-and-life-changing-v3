package com.selfcarehero.nativeapp

import androidx.compose.ui.graphics.Color
import com.selfcarehero.nativeapp.data.AppDatabase
import com.selfcarehero.nativeapp.domain.ThemePersonalizationSettings
import com.selfcarehero.nativeapp.ui.GrowthHub
import com.selfcarehero.nativeapp.ui.SanctuaryRoute
import com.selfcarehero.nativeapp.ui.theme.buildStyleConfig
import com.selfcarehero.nativeapp.ui.theme.parseHexColorOrNull
import com.selfcarehero.nativeapp.widget.SelfCareHeroWidgetProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Chunk3UiAndWidgetContractTest {

    @Test
    fun navigationRoutesAndGrowthHubsMatchParitySpec() {
        val routes = SanctuaryRoute.entries.map { it.route }
        assertEquals(15, routes.size)
        assertTrue(
            routes.containsAll(
                listOf(
                    "today",
                    "plan",
                    "timeblocking",
                    "learn",
                    "vault",
                    "you",
                    "growth",
                    "insights",
                    "reflect",
                    "urge",
                    "settings",
                    "reminders",
                    "plugins",
                    "plugin_editor",
                    "plugin_detail"
                )
            )
        )

        val hubs = GrowthHub.entries
        assertEquals(14, hubs.size)
        assertTrue(hubs.any { it == GrowthHub.SYSTEMS })
        assertTrue(hubs.any { it == GrowthHub.BODY })
        assertTrue(hubs.any { it == GrowthHub.STUDIO })
        assertTrue(hubs.any { it == GrowthHub.COMPOUNDING })
        assertTrue(hubs.any { it == GrowthHub.VIRTUES })
        assertTrue(hubs.any { it == GrowthHub.LIFE_ATLAS })
    }

    @Test
    fun themePresetsHexParsingAndDensityConfigWorkAccurately() {
        val parsed = parseHexColorOrNull("#3D7D62")
        assertNotNull(parsed)
        assertEquals(Color(0xFF3D7D62), parsed)
        assertNull(parseHexColorOrNull("invalid"))

        val style = buildStyleConfig(
            settings = ThemePersonalizationSettings(
                activePreset = "compact_productivity",
                layoutDensity = "compact",
                borderRadiusFactor = 0.8,
                customAccentColor = "#3B82F6",
                enableHaptics = false,
                soundTunePreference = "muted"
            ),
            presetOverride = null,
            isDark = true
        )
        assertEquals("compact_grid", style.presetId)
        assertEquals("compact", style.density)
        assertEquals(Color(0xFF3B82F6), style.accentColor)
        assertEquals(0.8f, style.borderRadiusFactor, 0.01f)
        assertEquals(false, style.hapticsEnabled)
        assertEquals(false, style.soundEnabled)

        val defaultStyle = buildStyleConfig(
            settings = ThemePersonalizationSettings(),
            presetOverride = null,
            isDark = false
        )
        assertEquals("ink_ember_default", defaultStyle.presetId)
        assertEquals(Color(0xFFA5583E), defaultStyle.accentColor)
    }

    @Test
    fun databaseMigrationAndWidgetActionConstantsAreValid() {
        assertEquals(1, AppDatabase.MIGRATION_1_2.startVersion)
        assertEquals(2, AppDatabase.MIGRATION_1_2.endVersion)
        assertEquals(2, AppDatabase.MIGRATION_2_3.startVersion)
        assertEquals(3, AppDatabase.MIGRATION_2_3.endVersion)
        assertEquals("com.selfcarehero.nativeapp.ACTION_WIDGET_UPDATE", SelfCareHeroWidgetProvider.ACTION_WIDGET_UPDATE)
    }
}
