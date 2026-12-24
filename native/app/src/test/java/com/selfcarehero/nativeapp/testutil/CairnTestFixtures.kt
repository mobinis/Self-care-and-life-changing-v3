package com.selfcarehero.nativeapp.testutil

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import com.selfcarehero.nativeapp.data.AppDatabase
import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.SeedDataFactory
import java.io.File
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.util.concurrent.atomic.AtomicInteger

/**
 * Shared deterministic clocks, seeded fixtures, and Robolectric storage cleanup helpers.
 */
object CairnTestFixtures {
    const val FIXED_EPOCH_MS: Long = 1_797_595_200_000L // 2026-12-18T12:00:00Z
    const val FIXED_TODAY: String = "2026-12-18"

    val utcClock: Clock = Clock.fixed(Instant.ofEpochMilli(FIXED_EPOCH_MS), ZoneId.of("UTC"))
    val newYorkClock: Clock = Clock.fixed(Instant.ofEpochMilli(FIXED_EPOCH_MS), ZoneId.of("America/New_York"))
    val tokyoClock: Clock = Clock.fixed(Instant.ofEpochMilli(FIXED_EPOCH_MS), ZoneId.of("Asia/Tokyo"))

    private val trackedViewModelStore = ViewModelStore()
    private val trackedViewModelSeq = AtomicInteger(0)

    fun freshState(clock: Clock = utcClock): AppState = SeedDataFactory.createInitialState(clock)

    /**
     * Registers a test-created [ViewModel] so [clearTrackedViewModels] / [resetRobolectricAppStorage]
     * invokes its real lifecycle clear (cancelling `viewModelScope` and calling `onCleared()`).
     */
    fun <T : ViewModel> trackForCleanup(viewModel: T): T {
        val key = "cairn_test_vm_${trackedViewModelSeq.incrementAndGet()}"
        val factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <VM : ViewModel> create(modelClass: Class<VM>): VM = viewModel as VM
        }
        synchronized(trackedViewModelStore) {
            ViewModelProvider(trackedViewModelStore, factory)[key, viewModel::class.java]
        }
        return viewModel
    }

    fun clearTrackedViewModels() {
        synchronized(trackedViewModelStore) {
            trackedViewModelStore.clear()
        }
        AsyncTestAwait.drainMainLooper()
    }

    fun resetRobolectricAppStorage(context: Context) {
        clearTrackedViewModels()
        AppDatabase.resetInstanceForTesting()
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
