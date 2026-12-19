package com.selfcarehero.nativeapp.testutil

import android.os.Looper
import org.junit.Assert.fail
import org.robolectric.Shadows
import java.util.concurrent.locks.LockSupport

/**
 * Deterministic monotonic async waiter for Robolectric & ViewModel background tests.
 * Uses System.nanoTime() so wall-clock adjustments cannot break timeouts, and pumps
 * Android's main Looper between checks.
 */
object AsyncTestAwait {

    private const val NANOS_PER_MS = 1_000_000L

    fun drainMainLooper() {
        runCatching {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
        }
    }

    fun awaitCondition(
        timeoutMs: Long = 10_000L,
        pollIntervalMs: Long = 15L,
        description: String = "async condition",
        condition: () -> Boolean
    ) {
        val deadlineNanos = System.nanoTime() + (timeoutMs.coerceAtLeast(100L) * NANOS_PER_MS)
        while (true) {
            drainMainLooper()
            if (condition()) return
            val remainingNanos = deadlineNanos - System.nanoTime()
            if (remainingNanos <= 0L) {
                fail("Timed out after ${timeoutMs}ms waiting for $description")
            }
            LockSupport.parkNanos(minOf(pollIntervalMs * NANOS_PER_MS, remainingNanos))
        }
    }

    fun <T> awaitValue(
        timeoutMs: Long = 10_000L,
        pollIntervalMs: Long = 15L,
        description: String = "non-null async value",
        producer: () -> T?
    ): T {
        var latest: T? = null
        awaitCondition(timeoutMs = timeoutMs, pollIntervalMs = pollIntervalMs, description = description) {
            latest = producer()
            latest != null
        }
        return checkNotNull(latest)
    }
}
