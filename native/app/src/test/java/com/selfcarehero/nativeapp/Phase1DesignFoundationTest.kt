package com.selfcarehero.nativeapp

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.selfcarehero.nativeapp.domain.ThemePersonalizationSettings
import com.selfcarehero.nativeapp.ui.theme.CairnButterYellowLight
import com.selfcarehero.nativeapp.ui.theme.CairnSageLight
import com.selfcarehero.nativeapp.ui.theme.CairnSoftGreenLight
import com.selfcarehero.nativeapp.ui.theme.CairnTerracottaLight
import com.selfcarehero.nativeapp.ui.theme.InkEmberDarkBg
import com.selfcarehero.nativeapp.ui.theme.InkEmberDarkEmber
import com.selfcarehero.nativeapp.ui.theme.InkEmberDarkEmberText
import com.selfcarehero.nativeapp.ui.theme.InkEmberDarkOnEmber
import com.selfcarehero.nativeapp.ui.theme.InkEmberDarkSurface
import com.selfcarehero.nativeapp.ui.theme.InkEmberDarkText
import com.selfcarehero.nativeapp.ui.theme.InkEmberDarkText2
import com.selfcarehero.nativeapp.ui.theme.InkEmberLightBg
import com.selfcarehero.nativeapp.ui.theme.InkEmberLightEmber
import com.selfcarehero.nativeapp.ui.theme.InkEmberLightEmberText
import com.selfcarehero.nativeapp.ui.theme.InkEmberLightOnEmber
import com.selfcarehero.nativeapp.ui.theme.InkEmberLightSunken
import com.selfcarehero.nativeapp.ui.theme.InkEmberLightSurface
import com.selfcarehero.nativeapp.ui.theme.InkEmberLightText
import com.selfcarehero.nativeapp.ui.theme.InkEmberLightText2
import com.selfcarehero.nativeapp.ui.theme.buildStyleConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.math.max
import kotlin.math.min

class Phase1DesignFoundationTest {

    private fun contrastRatio(a: Color, b: Color): Float {
        val la = a.luminance()
        val lb = b.luminance()
        return (max(la, lb) + 0.05f) / (min(la, lb) + 0.05f)
    }

    private fun resolveNativeAppDir(): File {
        val candidates = listOf(File("native/app"), File("."), File("app"), File("../app"))
        return candidates.firstOrNull {
            File(it, "src/main/AndroidManifest.xml").exists() &&
                File(it, "src/main/java/com/selfcarehero/nativeapp/MainActivity.kt").exists()
        } ?: error("Unable to locate native/app directory")
    }

    private fun readMainSource(rel: String): String {
        val file = File(resolveNativeAppDir(), "src/main/java/com/selfcarehero/nativeapp/$rel")
        assertTrue("Missing source file: $rel", file.exists())
        return file.readText()
    }

    @Test
    fun warmPaperLightPaletteMatchesReferenceIdentityAndPassesWcagAa() {
        assertEquals(Color(0xFFF7F4EC), InkEmberLightBg)
        assertEquals(Color(0xFFEEE9DD), InkEmberLightSunken)
        assertEquals(Color(0xFF302F29), InkEmberLightText)
        assertEquals(Color(0xFF84947A), CairnSageLight)
        assertEquals(Color(0xFFC77D62), CairnTerracottaLight)
        assertEquals(Color(0xFFE9CF83), CairnButterYellowLight)
        assertEquals(Color(0xFFDCE6D6), CairnSoftGreenLight)

        assertTrue(contrastRatio(InkEmberLightText, InkEmberLightBg) >= 4.5f)
        assertTrue(contrastRatio(InkEmberLightText, InkEmberLightSurface) >= 4.5f)
        assertTrue(contrastRatio(InkEmberLightText, InkEmberLightSunken) >= 4.5f)
        assertTrue(contrastRatio(InkEmberLightText2, InkEmberLightBg) >= 4.5f)
        assertTrue(contrastRatio(InkEmberLightText2, InkEmberLightSunken) >= 4.5f)
        assertTrue(contrastRatio(InkEmberLightOnEmber, InkEmberLightEmber) >= 4.5f)
        assertTrue(contrastRatio(InkEmberLightEmberText, InkEmberLightBg) >= 4.5f)
    }

    @Test
    fun warmEveningDarkPaletteAvoidsPureBlackAndPassesWcagAa() {
        // Warm evening charcoal must remain lifted above pure black
        assertTrue(InkEmberDarkBg.red > 0.08f && InkEmberDarkBg.green > 0.08f && InkEmberDarkBg.blue > 0.06f)
        assertTrue(InkEmberDarkSurface.luminance() > InkEmberDarkBg.luminance())

        assertTrue(contrastRatio(InkEmberDarkText, InkEmberDarkBg) >= 4.5f)
        assertTrue(contrastRatio(InkEmberDarkText, InkEmberDarkSurface) >= 4.5f)
        assertTrue(contrastRatio(InkEmberDarkText2, InkEmberDarkBg) >= 4.5f)
        assertTrue(contrastRatio(InkEmberDarkText2, InkEmberDarkSurface) >= 4.5f)
        assertTrue(contrastRatio(InkEmberDarkOnEmber, InkEmberDarkEmber) >= 4.5f)
        assertTrue(contrastRatio(InkEmberDarkEmberText, InkEmberDarkBg) >= 4.5f)
    }

    @Test
    fun densityAndReducedMotionTokensScaleConsistently() {
        val compact = buildStyleConfig(
            settings = ThemePersonalizationSettings(layoutDensity = "compact", reducedMotion = true),
            presetOverride = null,
            isDark = false
        )
        val comfortable = buildStyleConfig(
            settings = ThemePersonalizationSettings(layoutDensity = "comfortable", reducedMotion = false),
            presetOverride = null,
            isDark = false
        )
        val spacious = buildStyleConfig(
            settings = ThemePersonalizationSettings(layoutDensity = "spacious", reducedMotion = false),
            presetOverride = null,
            isDark = true
        )

        assertTrue(compact.cardPadding < comfortable.cardPadding)
        assertTrue(comfortable.cardPadding < spacious.cardPadding)
        assertTrue(compact.sectionGap < comfortable.sectionGap)
        assertTrue(comfortable.sectionGap < spacious.sectionGap)
        assertEquals(0, compact.effectiveMotionShortMs)
        assertEquals(0, compact.effectiveMotionMediumMs)
        assertTrue(comfortable.effectiveMotionMediumMs > 0)
    }

    @Test
    fun designKitProvidesSemanticPhase1PrimitivesAndRespectsAccessibilityAndMotion() {
        val kit = readMainSource("ui/components/CairnDesignKit.kt")
        val depth = readMainSource("ui/components/SanctuaryDepthWidgets.kt")

        listOf(
            "fun CairnEditorialDivider(",
            "fun CairnListRow(",
            "fun CairnEmptyState(",
            "fun CairnProgressTrack(",
            "fun CairnStatusDot(",
            "fun CairnSearchField(",
            "fun CairnTimelineBlockSurface("
        ).forEach { sig ->
            assertTrue("Expected $sig in CairnDesignKit.kt", kit.contains(sig))
        }
        assertFalse("CairnDesignKit must not use raw Color.White/Black/0x", Regex("""\bColor\.(White|Black)\b|Color\(0x""").containsMatchIn(kit))
        assertTrue("LivingCairnStackCard must honor style.reducedMotion", depth.contains("val motePhase = if (style.reducedMotion)"))
    }
}
