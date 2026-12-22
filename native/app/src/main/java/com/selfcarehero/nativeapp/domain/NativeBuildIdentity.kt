package com.selfcarehero.nativeapp.domain

object NativeBuildIdentity {
    const val DEFAULT_APP_NAME = "Cairn Native"
    const val DEFAULT_BUILD_KIND = "Native build"
    const val LOGCAT_TAG = "CairnBuildIdentity"
    const val LOGCAT_PREFIX = "CAIRN_BUILD_IDENTITY|"

    private val UNSAFE_TOKEN_REGEX = Regex("[^A-Za-z0-9._:/+-]")

    fun sanitizeToken(raw: String, fallback: String = ""): String {
        val cleaned = raw.trim().replace(UNSAFE_TOKEN_REGEX, "").take(64)
        return cleaned.ifEmpty { fallback }
    }

    fun formatBuildInfoLine(
        appName: String = DEFAULT_APP_NAME,
        buildKind: String = DEFAULT_BUILD_KIND,
        versionName: String,
        versionCode: Long,
        buildTimeUtc: String,
        sourceHash: String,
        gitSha: String = "",
        buildRunId: String = "",
        debugMarker: String = ""
    ): String {
        val safeApp = appName.trim().ifEmpty { DEFAULT_APP_NAME }
        val safeKind = buildKind.trim().ifEmpty { DEFAULT_BUILD_KIND }
        val safeVer = versionName.trim().ifEmpty { "unknown" }
        val safeTime = buildTimeUtc.trim().ifEmpty { "unknown" }
        val safeHash = sourceHash.trim().ifEmpty { "unknown" }
        val safeGit = sanitizeToken(gitSha)
        val safeRun = sanitizeToken(buildRunId)
        val safeMarker = sanitizeToken(debugMarker)
        val headerName = if (safeApp.equals("Cairn", ignoreCase = true) && safeKind.startsWith("Native", ignoreCase = true)) {
            DEFAULT_APP_NAME
        } else {
            safeApp
        }
        return buildString {
            append("$headerName · v$safeVer ($versionCode) · $safeTime · $safeHash")
            if (safeGit.isNotEmpty()) append(" · git=${safeGit.take(10)}")
            if (safeRun.isNotEmpty()) append(" · run=$safeRun")
            if (safeMarker.isNotEmpty()) append(" · marker=$safeMarker")
        }
    }

    fun formatLogcatIdentityLine(
        packageName: String,
        versionName: String,
        versionCode: Long,
        gitSha: String,
        buildRunId: String,
        sourceHash: String,
        buildTimeUtc: String,
        debugMarker: String = ""
    ): String {
        return buildString {
            append(LOGCAT_PREFIX)
            append("pkg=").append(sanitizeToken(packageName, "unknown"))
            append("|ver=").append(sanitizeToken(versionName, "unknown"))
            append("|code=").append(versionCode)
            append("|git=").append(sanitizeToken(gitSha, "local"))
            append("|run=").append(sanitizeToken(buildRunId, "local"))
            append("|hash=").append(sanitizeToken(sourceHash, "unknown"))
            append("|time=").append(sanitizeToken(buildTimeUtc, "unknown"))
            val safeMarker = sanitizeToken(debugMarker)
            if (safeMarker.isNotEmpty()) {
                append("|marker=").append(safeMarker)
            }
        }
    }
}

