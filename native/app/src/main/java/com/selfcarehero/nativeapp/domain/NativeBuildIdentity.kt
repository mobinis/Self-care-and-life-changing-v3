package com.selfcarehero.nativeapp.domain

object NativeBuildIdentity {
    const val DEFAULT_APP_NAME = "Self-Care Hero Native"
    const val DEFAULT_BUILD_KIND = "Native build"

    fun formatBuildInfoLine(
        appName: String = DEFAULT_APP_NAME,
        buildKind: String = DEFAULT_BUILD_KIND,
        versionName: String,
        versionCode: Long,
        buildTimeUtc: String,
        sourceHash: String
    ): String {
        val safeApp = appName.trim().ifEmpty { DEFAULT_APP_NAME }
        val safeKind = buildKind.trim().ifEmpty { DEFAULT_BUILD_KIND }
        val safeVer = versionName.trim().ifEmpty { "unknown" }
        val safeTime = buildTimeUtc.trim().ifEmpty { "unknown" }
        val safeHash = sourceHash.trim().ifEmpty { "unknown" }
        return "$safeApp | $safeKind | v$safeVer ($versionCode) | built $safeTime | src $safeHash"
    }
}
