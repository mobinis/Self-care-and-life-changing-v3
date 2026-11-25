package com.selfcarehero.nativeapp

import android.app.Application
import android.os.StrictMode
import com.selfcarehero.nativeapp.domain.LocalCrashReporter
import com.selfcarehero.nativeapp.domain.NativeBuildIdentity

class SelfCareHeroApp : Application() {
    override fun onCreate() {
        super.onCreate()
        val buildInfoLine = NativeBuildIdentity.formatBuildInfoLine(
            appName = BuildConfig.APP_DISPLAY_NAME,
            buildKind = BuildConfig.BUILD_TYPE_LABEL,
            versionName = BuildConfig.VERSION_NAME,
            versionCode = BuildConfig.VERSION_CODE.toLong(),
            buildTimeUtc = BuildConfig.BUILD_TIME_UTC,
            sourceHash = BuildConfig.SOURCE_HASH
        )
        LocalCrashReporter.installGlobalHandler(this, buildInfoLine)

        if (BuildConfig.DEBUG) {
            StrictMode.setThreadPolicy(
                StrictMode.ThreadPolicy.Builder()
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
