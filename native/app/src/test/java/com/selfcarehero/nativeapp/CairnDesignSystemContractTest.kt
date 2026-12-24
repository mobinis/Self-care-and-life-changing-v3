package com.selfcarehero.nativeapp

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.selfcarehero.nativeapp.ui.theme.InkEmberDarkBg
import com.selfcarehero.nativeapp.ui.theme.InkEmberDarkCanopy
import com.selfcarehero.nativeapp.ui.theme.InkEmberDarkCanopySoft
import com.selfcarehero.nativeapp.ui.theme.InkEmberDarkDanger
import com.selfcarehero.nativeapp.ui.theme.InkEmberDarkDangerSoft
import com.selfcarehero.nativeapp.ui.theme.InkEmberDarkEmber
import com.selfcarehero.nativeapp.ui.theme.InkEmberDarkEmberText
import com.selfcarehero.nativeapp.ui.theme.InkEmberDarkFocus
import com.selfcarehero.nativeapp.ui.theme.InkEmberDarkInfo
import com.selfcarehero.nativeapp.ui.theme.InkEmberDarkInfoSoft
import com.selfcarehero.nativeapp.ui.theme.InkEmberDarkOk
import com.selfcarehero.nativeapp.ui.theme.InkEmberDarkOkSoft
import com.selfcarehero.nativeapp.ui.theme.InkEmberDarkOnEmber
import com.selfcarehero.nativeapp.ui.theme.InkEmberDarkOnPrimary
import com.selfcarehero.nativeapp.ui.theme.InkEmberDarkPrimary
import com.selfcarehero.nativeapp.ui.theme.InkEmberDarkSelection
import com.selfcarehero.nativeapp.ui.theme.InkEmberDarkSelectionSoft
import com.selfcarehero.nativeapp.ui.theme.InkEmberDarkSurface
import com.selfcarehero.nativeapp.ui.theme.InkEmberDarkText
import com.selfcarehero.nativeapp.ui.theme.InkEmberDarkText2
import com.selfcarehero.nativeapp.ui.theme.InkEmberDarkText3
import com.selfcarehero.nativeapp.ui.theme.InkEmberDarkWarn
import com.selfcarehero.nativeapp.ui.theme.InkEmberDarkWarnSoft
import com.selfcarehero.nativeapp.ui.theme.InkEmberLightBg
import com.selfcarehero.nativeapp.ui.theme.InkEmberLightCanopy
import com.selfcarehero.nativeapp.ui.theme.InkEmberLightCanopySoft
import com.selfcarehero.nativeapp.ui.theme.InkEmberLightDanger
import com.selfcarehero.nativeapp.ui.theme.InkEmberLightDangerSoft
import com.selfcarehero.nativeapp.ui.theme.InkEmberLightEmber
import com.selfcarehero.nativeapp.ui.theme.InkEmberLightEmberText
import com.selfcarehero.nativeapp.ui.theme.InkEmberLightFocus
import com.selfcarehero.nativeapp.ui.theme.InkEmberLightInfo
import com.selfcarehero.nativeapp.ui.theme.InkEmberLightInfoSoft
import com.selfcarehero.nativeapp.ui.theme.InkEmberLightOk
import com.selfcarehero.nativeapp.ui.theme.InkEmberLightOkSoft
import com.selfcarehero.nativeapp.ui.theme.InkEmberLightOnEmber
import com.selfcarehero.nativeapp.ui.theme.InkEmberLightOnPrimary
import com.selfcarehero.nativeapp.ui.theme.InkEmberLightPrimary
import com.selfcarehero.nativeapp.ui.theme.InkEmberLightSelection
import com.selfcarehero.nativeapp.ui.theme.InkEmberLightSelectionSoft
import com.selfcarehero.nativeapp.ui.theme.InkEmberLightSurface
import com.selfcarehero.nativeapp.ui.theme.InkEmberLightText
import com.selfcarehero.nativeapp.ui.theme.InkEmberLightText2
import com.selfcarehero.nativeapp.ui.theme.InkEmberLightText3
import com.selfcarehero.nativeapp.ui.theme.InkEmberLightWarn
import com.selfcarehero.nativeapp.ui.theme.InkEmberLightWarnSoft
import com.selfcarehero.nativeapp.ui.theme.buildColorSchemeForPreset
import com.selfcarehero.nativeapp.ui.theme.buildStyleConfig
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.math.max
import kotlin.math.min

class CairnDesignSystemContractTest {

    private fun contrastRatio(a: Color, b: Color): Float {
        val la = a.luminance()
        val lb = b.luminance()
        val bright = max(la, lb)
        val dark = min(la, lb)
        return (bright + 0.05f) / (dark + 0.05f)
    }

    private fun assertContrastAtLeast(label: String, fg: Color, bg: Color, minRatio: Float) {
        val ratio = contrastRatio(fg, bg)
        assertTrue("$label contrast $ratio < $minRatio", ratio >= minRatio)
    }

    @Test
    fun lightSemanticTokensMeetWcagAaContrast() {
        assertContrastAtLeast("light text/bg", InkEmberLightText, InkEmberLightBg, 4.5f)
        assertContrastAtLeast("light text/surface", InkEmberLightText, InkEmberLightSurface, 4.5f)
        assertContrastAtLeast("light text2/surface", InkEmberLightText2, InkEmberLightSurface, 4.5f)
        assertContrastAtLeast("light text3/surface", InkEmberLightText3, InkEmberLightSurface, 4.5f)
        assertContrastAtLeast("light onPrimary/primary", InkEmberLightOnPrimary, InkEmberLightPrimary, 4.5f)
        assertContrastAtLeast("light onEmber/ember", InkEmberLightOnEmber, InkEmberLightEmber, 4.5f)
        assertContrastAtLeast("light emberText/surface", InkEmberLightEmberText, InkEmberLightSurface, 4.5f)
        assertContrastAtLeast("light ok/okSoft", InkEmberLightOk, InkEmberLightOkSoft, 4.5f)
        assertContrastAtLeast("light warn/warnSoft", InkEmberLightWarn, InkEmberLightWarnSoft, 4.5f)
        assertContrastAtLeast("light danger/dangerSoft", InkEmberLightDanger, InkEmberLightDangerSoft, 4.5f)
        assertContrastAtLeast("light info/infoSoft", InkEmberLightInfo, InkEmberLightInfoSoft, 4.5f)
        assertContrastAtLeast("light selection/selectionSoft", InkEmberLightSelection, InkEmberLightSelectionSoft, 4.5f)
        assertContrastAtLeast("light canopy/canopySoft", InkEmberLightCanopy, InkEmberLightCanopySoft, 4.5f)
        assertContrastAtLeast("light focus/surface UI", InkEmberLightFocus, InkEmberLightSurface, 3.0f)
    }

    @Test
    fun darkSemanticTokensMeetWcagAaContrastIncludingOnError() {
        assertContrastAtLeast("dark text/bg", InkEmberDarkText, InkEmberDarkBg, 4.5f)
        assertContrastAtLeast("dark text/surface", InkEmberDarkText, InkEmberDarkSurface, 4.5f)
        assertContrastAtLeast("dark text2/surface", InkEmberDarkText2, InkEmberDarkSurface, 4.5f)
        assertContrastAtLeast("dark text3/surface", InkEmberDarkText3, InkEmberDarkSurface, 4.5f)
        assertContrastAtLeast("dark onPrimary/primary", InkEmberDarkOnPrimary, InkEmberDarkPrimary, 4.5f)
        assertContrastAtLeast("dark onEmber/ember", InkEmberDarkOnEmber, InkEmberDarkEmber, 4.5f)
        assertContrastAtLeast("dark emberText/surface", InkEmberDarkEmberText, InkEmberDarkSurface, 4.5f)
        assertContrastAtLeast("dark ok/okSoft", InkEmberDarkOk, InkEmberDarkOkSoft, 4.5f)
        assertContrastAtLeast("dark warn/warnSoft", InkEmberDarkWarn, InkEmberDarkWarnSoft, 4.5f)
        assertContrastAtLeast("dark danger/dangerSoft", InkEmberDarkDanger, InkEmberDarkDangerSoft, 4.5f)
        assertContrastAtLeast("dark info/infoSoft", InkEmberDarkInfo, InkEmberDarkInfoSoft, 4.5f)
        assertContrastAtLeast("dark selection/selectionSoft", InkEmberDarkSelection, InkEmberDarkSelectionSoft, 4.5f)
        assertContrastAtLeast("dark canopy/canopySoft", InkEmberDarkCanopy, InkEmberDarkCanopySoft, 4.5f)
        assertContrastAtLeast("dark focus/surface UI", InkEmberDarkFocus, InkEmberDarkSurface, 3.0f)

        val darkStyle = buildStyleConfig(settings = null, presetOverride = "ink_ember_default", isDark = true)
        val darkScheme = buildColorSchemeForPreset(darkStyle, isDark = true)
        assertContrastAtLeast("dark colorScheme onError/error", darkScheme.onError, darkScheme.error, 4.5f)
    }

    @Test
    fun designKitEnforces48dpTargetsAndZeroRawColors() {
        val kitFile = listOf(
            File("src/main/java/com/selfcarehero/nativeapp/ui/components/CairnDesignKit.kt"),
            File("app/src/main/java/com/selfcarehero/nativeapp/ui/components/CairnDesignKit.kt"),
            File("native/app/src/main/java/com/selfcarehero/nativeapp/ui/components/CairnDesignKit.kt")
        ).firstOrNull { it.exists() }
        assertTrue("CairnDesignKit.kt must exist", kitFile != null)
        val src = kitFile!!.readText()
        assertTrue("CairnPrimaryButton must enforce 48dp", src.contains("min = 48.dp"))
        assertTrue("CairnDesignKit must expose CairnTextButton", src.contains("fun CairnTextButton("))
        assertTrue("CairnDesignKit must expose CairnDestructiveButton", src.contains("fun CairnDestructiveButton("))
        assertTrue("CairnDesignKit must expose CairnIconButton", src.contains("fun CairnIconButton("))
        assertTrue("CairnDesignKit must expose CairnTextField", src.contains("fun CairnTextField("))
        assertTrue("CairnDesignKit must expose CairnStatusBanner", src.contains("fun CairnStatusBanner("))
        assertTrue("CairnDesignKit must expose CairnMetadataRow", src.contains("fun CairnMetadataRow("))
        assertTrue("CairnDesignKit must expose CairnResourceRow", src.contains("fun CairnResourceRow("))
        assertTrue("CairnDesignKit must expose CairnActionPanel", src.contains("fun CairnActionPanel("))
        assertTrue("No raw Color(0x...) in CairnDesignKit", !src.contains("Color(0x"))
        assertTrue("No FontWeight.Black in CairnDesignKit", !src.contains("FontWeight.Black"))
    }
}
