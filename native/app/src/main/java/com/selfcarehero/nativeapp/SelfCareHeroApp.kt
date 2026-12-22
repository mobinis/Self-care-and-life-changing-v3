package com.selfcarehero.nativeapp

import android.app.Application
import android.os.StrictMode
import android.util.Log
import com.selfcarehero.nativeapp.domain.LocalCrashReporter
import com.selfcarehero.nativeapp.domain.NativeBuildIdentity

class SelfCareHeroApp : Application() {
    override fun onCreate() {
        super.onCreate()
        val debugMarker = if (BuildConfig.DEBUG) BuildConfig.DEBUG_BUILD_MARKER else ""
        val buildInfoLine = NativeBuildIdentity.formatBuildInfoLine(
            appName = BuildConfig.APP_DISPLAY_NAME,
            buildKind = BuildConfig.BUILD_TYPE_LABEL,
            versionName = BuildConfig.VERSION_NAME,
            versionCode = BuildConfig.VERSION_CODE.toLong(),
            buildTimeUtc = BuildConfig.BUILD_TIME_UTC,
            sourceHash = BuildConfig.SOURCE_HASH,
            gitSha = BuildConfig.GIT_COMMIT_SHA,
            buildRunId = BuildConfig.BUILD_RUN_ID,
            debugMarker = debugMarker
        )
        Log.i(
            NativeBuildIdentity.LOGCAT_TAG,
            NativeBuildIdentity.formatLogcatIdentityLine(
                packageName = packageName,
                versionName = BuildConfig.VERSION_NAME,
                versionCode = BuildConfig.VERSION_CODE.toLong(),
                gitSha = BuildConfig.GIT_COMMIT_SHA,
                buildRunId = BuildConfig.BUILD_RUN_ID,
                sourceHash = BuildConfig.SOURCE_HASH,
                buildTimeUtc = BuildConfig.BUILD_TIME_UTC,
                debugMarker = debugMarker
            )
        )
        LocalCrashReporter.installGlobalHandler(this, buildInfoLine)

        if (BuildConfig.DEBUG) {
            StrictMode.setThreadPolicy(
                StrictMode.ThreadPolicy.Builder()
                    .detectDiskReads()
                    .detectDiskWrites()
                    .detectNetwork()
                    .detectCustomSlowCalls()
                    .penaltyLog()
                    .build()
            )
            StrictMode.setVmPolicy(
                StrictMode.VmPolicy.Builder()
                    .detectLeakedSqlLiteObjects()
                    .detectLeakedClosableObjects()
                    .detectActivityLeaks()
                    .penaltyLog()
                    .build()
            )
        }
    }
}
