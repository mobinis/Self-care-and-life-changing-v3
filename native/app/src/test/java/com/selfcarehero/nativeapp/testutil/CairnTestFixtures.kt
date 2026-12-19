package com.selfcarehero.nativeapp.testutil

import android.content.Context
import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.SeedDataFactory
import java.io.File
import java.time.Clock
import java.time.Instant
import java.time.ZoneId

/**
 * Shared deterministic clocks, seeded fixtures, and Robolectric storage cleanup helpers.
 */
object CairnTestFixtures {
    const val FIXED_EPOCH_MS: Long = 1_797_595_200_000L // 2026-12-18T12:00:00Z
    const val FIXED_TODAY: String = "2026-12-18"

    val utcClock: Clock = Clock.fixed(Instant.ofEpochMilli(FIXED_EPOCH_MS), ZoneId.of("UTC"))
    val newYorkClock: Clock = Clock.fixed(Instant.ofEpochMilli(FIXED_EPOCH_MS), ZoneId.of("America/New_York"))
    val tokyoClock: Clock = Clock.fixed(Instant.ofEpochMilli(FIXED_EPOCH_MS), ZoneId.of("Asia/Tokyo"))

    fun freshState(clock: Clock = utcClock): AppState = SeedDataFactory.createInitialState(clock)

    fun resetRobolectricAppStorage(context: Context) {
        runCatching { context.deleteDatabase("selfcare_hero_sanctuary.db") }
        runCatching { context.deleteDatabase("selfcare_hero_db") }
        runCatching {
            File(context.filesDir, "cairn_plugins_v1").deleteRecursively()
            File(context.filesDir, "cairn_plugins_v2").deleteRecursively()
            File(context.filesDir, "datastore").deleteRecursively()
            File(context.filesDir, "backups").deleteRecursively()
        }
    }
}
