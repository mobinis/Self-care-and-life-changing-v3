package com.selfcarehero.nativeapp

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SkeletonSanityTest {
    @Test
    fun buildConfigUsesCleanNativePackageSuffix() {
        assertEquals("com.aistudio.selfcarehero.kzpvqw.native", BuildConfig.APPLICATION_ID)
        assertTrue(BuildConfig.VERSION_NAME.startsWith("3.0.0"))
        assertTrue(BuildConfig.VERSION_CODE >= 1)
    }

    @Test
    fun chunk2CoreDeclaresAlarmsWithoutSystemAlertWindow() {
        assertTrue(NativeCoreMetadata.CHUNK_LABEL.contains("Chunk 2"))
        assertTrue(NativeCoreMetadata.PERMISSION_PROFILE.contains("zero SYSTEM_ALERT_WINDOW"))
    }
}
