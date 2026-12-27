package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.domain.NativeBuildIdentity
import com.selfcarehero.nativeapp.domain.PersistedSelfTestState
import com.selfcarehero.nativeapp.domain.SelfTestDeviceInfoSnapshot
import com.selfcarehero.nativeapp.domain.SelfTestEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

class NativeIdentityContractTest {

    private fun resolveNativeAppDir(): File {
        val candidates = listOf(
            File("native/app"),
            File("."),
            File("app"),
            File("../app")
        )
        return candidates.firstOrNull {
            File(it, "src/main/AndroidManifest.xml").exists() &&
                File(it, "src/main/java/com/selfcarehero/nativeapp/MainActivity.kt").exists()
        } ?: error("Unable to locate native/app directory from working dir=${File("").absolutePath}")
    }

    @Test
    fun nativeAppContainsZeroWebViewReferences() {
        val mainDir = File(resolveNativeAppDir(), "src/main")
        val offending = mutableListOf<String>()
        val forbiddenTokens = listOf(
            "android.webkit.WebView",
            "WebView(",
            "addJavascriptInterface",
            "loadDataWithBaseURL"
        )
        mainDir.walkTopDown()
            .filter { it.isFile && it.extension in setOf("kt", "java", "xml") }
            .forEach { file ->
                val text = file.readText()
                forbiddenTokens.forEach { token ->
                    if (text.contains(token)) {
                        offending += "${file.relativeTo(mainDir).invariantSeparatorsPath}:$token"
                    }
                }
            }
        assertTrue("WebView usage is forbidden in native/: $offending", offending.isEmpty())
    }

    @Test
    fun nativeAppContainsZeroBundledWebAssets() {
        val mainDir = File(resolveNativeAppDir(), "src/main")
        val forbiddenNames = setOf(
            "index.html",
            "sw.js",
            "manifest.webmanifest",
            "cordova.js",
            "cordova_plugins.js",
            "capacitor.config.json",
            "registerSW.js"
        )
        val forbiddenFiles = mainDir.walkTopDown()
            .filter { it.isFile }
            .filter { file ->
                val rel = file.relativeTo(mainDir).invariantSeparatorsPath.lowercase()
                file.name in forbiddenNames ||
                    (file.name.startsWith("workbox-") && file.extension == "js") ||
                    rel.startsWith("assets/web/") ||
                    rel.startsWith("assets/public/")
            }
            .map { it.relativeTo(mainDir).invariantSeparatorsPath }
            .toList()
        assertTrue("Bundled web assets are forbidden in native/: $forbiddenFiles", forbiddenFiles.isEmpty())
    }

    @Test
    fun settingsScreenExposesSelfTestEntryAndNativeBuildAboutSection() {
        val appDir = resolveNativeAppDir()
        val settingsFile = File(appDir, "src/main/java/com/selfcarehero/nativeapp/ui/screens/SettingsScreen.kt")
        val content = settingsFile.readText()
        assertTrue(content.contains("\"selftest\" to \"Device self-test & checklist\""))
        assertTrue(content.contains("\"about\" to \"About\""))
        assertTrue(content.contains("BuildConfig.BUILD_TYPE_LABEL"))
        assertTrue(content.contains("BuildConfig.BUILD_TIME_UTC"))
        assertTrue(content.contains("BuildConfig.SOURCE_HASH"))
    }

    @Test
    fun buildGradleComputesBuildTimeAndSourceHashIntoBuildConfig() {
        val gradleFile = File(resolveNativeAppDir(), "build.gradle.kts")
        val gradleText = gradleFile.readText()
        assertTrue(gradleText.contains("\"APP_DISPLAY_NAME\""))
        assertTrue(gradleText.contains("\"BUILD_TYPE_LABEL\""))
        assertTrue(gradleText.contains("\\\"Native build\\\""))
        assertTrue(gradleText.contains("\"BUILD_TIME_UTC\""))
        assertTrue(gradleText.contains("\"SOURCE_HASH\""))
        assertTrue(gradleText.contains("\"GIT_COMMIT_SHA\""))
        assertTrue(gradleText.contains("\"BUILD_RUN_ID\""))
        assertTrue(gradleText.contains("\"DEBUG_BUILD_MARKER\""))
        assertFalse(BuildConfig.SOURCE_HASH.isBlank())
        assertFalse(BuildConfig.BUILD_TIME_UTC.isBlank())
        assertFalse(BuildConfig.GIT_COMMIT_SHA.isBlank())
        assertFalse(BuildConfig.BUILD_RUN_ID.isBlank())
        assertEquals("Native build", BuildConfig.BUILD_TYPE_LABEL)
    }

    @Test
    fun formatLogcatIdentityLineSanitizesTokensAndIncludesMarker() {
        val line = NativeBuildIdentity.formatLogcatIdentityLine(
            packageName = "io.github.mobinis.cairn",
            versionName = "3.6.0",
            versionCode = 37L,
            gitSha = "10a61293c76a928e90664c6facbb53369010501b",
            buildRunId = "50992431866",
            sourceHash = "abc123def456",
            buildTimeUtc = "2026-12-22T06:40:00Z",
            debugMarker = "ci-marker with spaces!|"
        )
        assertTrue(line.startsWith(NativeBuildIdentity.LOGCAT_PREFIX))
        assertTrue(line.contains("pkg=io.github.mobinis.cairn"))
        assertTrue(line.contains("git=10a61293c76a928e90664c6facbb53369010501b"))
        assertTrue(line.contains("run=50992431866"))
        assertTrue(line.contains("marker=ci-markerwithspaces"))
        assertFalse(line.contains(" "))
        assertFalse(line.contains("!"))
    }

    @Test
    fun formatBuildInfoLineAppendsGitRunAndMarkerOnlyWhenPresent() {
        val base = NativeBuildIdentity.formatBuildInfoLine(
            versionName = "3.6.0",
            versionCode = 37L,
            buildTimeUtc = "2026-12-22T06:40:00Z",
            sourceHash = "abc123def456"
        )
        assertFalse(base.contains("git="))
        assertFalse(base.contains("run="))
        assertFalse(base.contains("marker="))

        val extended = NativeBuildIdentity.formatBuildInfoLine(
            versionName = "3.6.0",
            versionCode = 37L,
            buildTimeUtc = "2026-12-22T06:40:00Z",
            sourceHash = "abc123def456",
            gitSha = "10a61293c76a928e90664c6facbb53369010501b",
            buildRunId = "50992431866",
            debugMarker = "probe-01"
        )
        assertTrue(extended.contains("git=10a61293c7"))
        assertTrue(extended.contains("run=50992431866"))
        assertTrue(extended.contains("marker=probe-01"))
    }

    @Test
    fun selfTestReportsStartWithExactNativeBuildIdentityLine() {
        val buildLine = NativeBuildIdentity.formatBuildInfoLine(
            appName = "Cairn",
            buildKind = "Native build",
            versionName = "3.0.0-rebootfix",
            versionCode = 4L,
            buildTimeUtc = "2026-11-25T12:00:00Z",
            sourceHash = "abc123def456"
        )
        val info = SelfTestDeviceInfoSnapshot(
            versionName = "3.0.0-rebootfix",
            versionCode = 4L,
            androidRelease = "15",
            sdkInt = 35,
            manufacturer = "Google",
            model = "Pixel",
            timeZoneId = "UTC",
            localeTag = "en-US",
            buildInfoLine = buildLine
        )
        val state = PersistedSelfTestState()
        val copyReport = SelfTestEngine.formatCopyReport(info, state, emptyList(), nowMs = 1_700_000_000_000L)
        val mdReport = SelfTestEngine.formatMarkdownReport(info, state, emptyList(), nowMs = 1_700_000_000_000L)
        val jsonReport = SelfTestEngine.formatJsonReport(info, state, emptyList(), nowMs = 1_700_000_000_000L)

        assertTrue(copyReport.startsWith(buildLine))
        assertTrue(mdReport.startsWith(buildLine))
        assertTrue(jsonReport.contains("\"buildInfoLine\": \"$buildLine\""))
    }

    @Test
    fun selfTestSectionAndMainActivityExposeFullSection2Controls() {
        val appDir = resolveNativeAppDir()
        val selfTestSection = File(appDir, "src/main/java/com/selfcarehero/nativeapp/ui/screens/SelfTestSection.kt").readText()
        assertTrue(selfTestSection.contains("Run everything"))
        assertTrue(selfTestSection.contains("NOT COVERED"))
        assertTrue(selfTestSection.contains("PROGRAMMATIC SCREEN TOUR"))
        assertTrue(selfTestSection.contains("DEEP ALARM TESTS AD1-AD20"))
        assertTrue(selfTestSection.contains("GUIDED LIVE PHONE TESTS GD1-GD20"))
        assertTrue(selfTestSection.contains("MY PHONE CHECKLIST C1-C18"))
        assertTrue(selfTestSection.contains("Intent.ACTION_SEND"))

        val mainActivity = File(appDir, "src/main/java/com/selfcarehero/nativeapp/MainActivity.kt").readText()
        assertTrue(mainActivity.contains("confirmScreenTourRouteRendered"))
        assertTrue(mainActivity.contains("Crash Recovery Report"))
    }

    @Test
    fun cairnBrandCopyContainsZeroLegacyNames() {
        val mainDir = File(resolveNativeAppDir(), "src/main")
        val stringsXml = File(mainDir, "res/values/strings.xml").readText()
        assertTrue(stringsXml.contains("<string name=\"app_name\">Cairn</string>"))

        val settingsText = File(mainDir, "java/com/selfcarehero/nativeapp/ui/screens/SettingsScreen.kt").readText()
        assertTrue(settingsText.contains("CairnMark("))
        assertTrue(settingsText.contains("\"Small stones, steady days.\""))
        assertTrue(settingsText.contains("BuildConfig.APP_DISPLAY_NAME"))

        val allowedInternalIds = setOf(
            "material_sanctuary",
            "sanctuary_core",
            "selfcare_hero_sanctuary.db",
            "bloomquest_salt_v1",
            "morning-sanctuary-hero"
        )
        val quotedRegex = Regex("\"([^\"\\\\]|\\\\.)*\"")
        val legacyBrandRegex = Regex("bloomquest|self-care hero|sanctuary", RegexOption.IGNORE_CASE)
        val offending = mutableListOf<String>()

        mainDir.walkTopDown()
            .filter { it.isFile && it.extension in setOf("kt", "java", "xml") }
            .forEach { file ->
                val rel = file.relativeTo(mainDir).invariantSeparatorsPath
                val text = file.readText()
                if (text.contains("ic_stat_sanctuary") || text.contains("com.aistudio.selfcarehero")) {
                    offending += "$rel:legacy_id_or_icon"
                }
                if (file.extension == "xml") {
                    if (legacyBrandRegex.containsMatchIn(text)) {
                        offending += "$rel:legacy_xml_brand"
                    }
                } else {
                    quotedRegex.findAll(text).forEach { match ->
                        val literal = match.value.removeSurrounding("\"")
                        if (literal !in allowedInternalIds && legacyBrandRegex.containsMatchIn(literal)) {
                            offending += "$rel:$literal"
                        }
                    }
                }
            }

        assertTrue("Legacy brand names found in user-visible strings: $offending", offending.isEmpty())
    }

    @Test
    fun cairnRawHexColorsStayInsideThemeAndIconDrawablesOnly() {
        val mainDir = File(resolveNativeAppDir(), "src/main")
        val ktRoot = File(mainDir, "java/com/selfcarehero/nativeapp")
        val offending = mutableListOf<String>()

        ktRoot.walkTopDown()
            .filter { it.isFile && it.extension == "kt" }
            .filterNot { it.relativeTo(ktRoot).invariantSeparatorsPath.startsWith("ui/theme/") }
            .forEach { file ->
                if (file.readText().contains("Color(0x")) {
                    offending += "kt:${file.relativeTo(ktRoot).invariantSeparatorsPath}"
                }
            }

        val layoutDir = File(mainDir, "res/layout")
        val hexRegex = Regex("#[0-9a-fA-F]{3,8}")
        layoutDir.walkTopDown()
            .filter { it.isFile && it.extension == "xml" }
            .forEach { file ->
                if (hexRegex.containsMatchIn(file.readText())) {
                    offending += "layout:${file.name}"
                }
            }

        assertTrue("Raw hex colors found outside theme/icon files: $offending", offending.isEmpty())
    }

    @Test
    fun manifestDeclaresExplicitExportFlagsPermissionsAndDirectBoot() {
        val manifestFile = File(resolveNativeAppDir(), "src/main/AndroidManifest.xml")
        val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(manifestFile)

        val permissions = mutableListOf<String>()
        val permNodes = doc.getElementsByTagName("uses-permission")
        for (i in 0 until permNodes.length) {
            val el = permNodes.item(i) as Element
            permissions += el.getAttribute("android:name")
        }
        assertFalse("SYSTEM_ALERT_WINDOW must never be declared", permissions.contains("android.permission.SYSTEM_ALERT_WINDOW"))
        assertTrue("INTERNET permission is required for opt-in Cloud AI Hub gateway", permissions.contains("android.permission.INTERNET"))
        assertTrue(permissions.contains("android.permission.ACCESS_NETWORK_STATE"))
        assertTrue(permissions.contains("android.permission.POST_NOTIFICATIONS"))
        assertTrue(permissions.contains("android.permission.FOREGROUND_SERVICE_MEDIA_PLAYBACK"))
        assertTrue(permissions.contains("android.permission.RECEIVE_BOOT_COMPLETED"))

        val appEl = doc.getElementsByTagName("application").item(0) as Element
        assertEquals("false", appEl.getAttribute("android:allowBackup"))
        assertEquals("false", appEl.getAttribute("android:usesCleartextTraffic"))
        assertEquals("true", appEl.getAttribute("android:enableOnBackInvokedCallback"))
        assertEquals("@string/app_name", appEl.getAttribute("android:label"))

        val componentExports = mutableMapOf<String, Boolean>()
        var hardAlarmEl: Element? = null
        var serviceEl: Element? = null
        var bootReceiverEl: Element? = null

        listOf("activity", "service", "receiver").forEach { tag ->
            val nodes = doc.getElementsByTagName(tag)
            for (i in 0 until nodes.length) {
                val el = nodes.item(i) as Element
                val name = el.getAttribute("android:name")
                assertTrue("Component $name must explicitly declare android:exported", el.hasAttribute("android:exported"))
                val exported = el.getAttribute("android:exported")
                assertTrue("Component $name android:exported must be true or false", exported == "true" || exported == "false")
                componentExports[name] = exported == "true"
                when (name) {
                    ".alarms.HardAlarmActivity" -> hardAlarmEl = el
                    ".alarms.AlarmRingingService" -> serviceEl = el
                    ".alarms.BootReceiver" -> bootReceiverEl = el
                }
            }
        }

        assertEquals(true, componentExports[".MainActivity"])
        assertEquals(true, componentExports[".alarms.BootReceiver"])
        assertEquals(true, componentExports[".widget.SelfCareHeroWidgetProvider"])
        assertEquals(false, componentExports[".alarms.HardAlarmActivity"])
        assertEquals(false, componentExports[".alarms.AlarmRingingService"])
        assertEquals(false, componentExports[".alarms.AlarmReceiver"])

        val alarmActivity = requireNotNull(hardAlarmEl)
        assertEquals("true", alarmActivity.getAttribute("android:directBootAware"))
        assertEquals("true", alarmActivity.getAttribute("android:showWhenLocked"))
        assertEquals("true", alarmActivity.getAttribute("android:turnScreenOn"))
        assertEquals("true", alarmActivity.getAttribute("android:excludeFromRecents"))

        val ringingService = requireNotNull(serviceEl)
        assertEquals("true", ringingService.getAttribute("android:directBootAware"))
        assertEquals("mediaPlayback", ringingService.getAttribute("android:foregroundServiceType"))

        val bootReceiver = requireNotNull(bootReceiverEl)
        assertEquals("true", bootReceiver.getAttribute("android:directBootAware"))
        val actionNodes = bootReceiver.getElementsByTagName("action")
        val bootActions = (0 until actionNodes.length).map { (actionNodes.item(it) as Element).getAttribute("android:name") }.toSet()
        assertTrue(
            bootActions.containsAll(
                listOf(
                    "android.intent.action.LOCKED_BOOT_COMPLETED",
                    "android.intent.action.BOOT_COMPLETED",
                    "android.intent.action.MY_PACKAGE_REPLACED",
                    "android.intent.action.TIME_SET",
                    "android.intent.action.TIMEZONE_CHANGED",
                    "android.intent.action.LOCALE_CHANGED",
                    "android.app.action.SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED"
                )
            )
        )
        assertFalse(
            "Obsolete QUICKBOOT_POWERON action must not be exported",
            manifestFile.readText().contains("QUICKBOOT_POWERON")
        )
    }

    @Test
    fun cairnIconDrawablesContainZeroGradientsOrShadows() {
        val resDir = File(resolveNativeAppDir(), "src/main/res")
        val drawableDir = File(resDir, "drawable")
        val mipmapDir = File(resDir, "mipmap-anydpi-v26")

        assertTrue(File(drawableDir, "ic_launcher_foreground.xml").exists())
        assertTrue(File(drawableDir, "ic_launcher_monochrome.xml").exists())
        assertTrue(File(drawableDir, "ic_stat_cairn.xml").exists())
        assertTrue(File(mipmapDir, "ic_launcher.xml").exists())
        assertTrue(File(mipmapDir, "ic_launcher_round.xml").exists())
        assertFalse("Old ic_stat_sanctuary.xml must stay removed", File(drawableDir, "ic_stat_sanctuary.xml").exists())

        val offending = mutableListOf<String>()
        listOf(drawableDir, mipmapDir).forEach { dir ->
            dir.listFiles()?.filter { it.isFile && it.extension == "xml" }?.forEach { file ->
                val text = file.readText().lowercase()
                if (text.contains("<gradient") || text.contains("shadow")) {
                    offending += file.name
                }
            }
        }
        assertTrue("Icon drawables must be solid flat shapes only: $offending", offending.isEmpty())
    }
}
