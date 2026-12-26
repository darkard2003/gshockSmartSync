package org.avmedia.gshockGoogleSync.core.ui

import kotlinx.coroutines.delay

/**
 * Monotonic millisecond clock suitable for measuring busy indicator durations
 * without being affected by NTP or manual wall-clock adjustments.
 */
fun monotonicNowMs(): Long = System.nanoTime() / 1_000_000L

/**
 * Ensures non-suspending / fire-and-forget BLE writes keep loading indicators
 * and disabled controls visible for at least [minDurationMs] so feedback
 * actually renders and prevents rapid duplicate taps during transmission.
 */
suspend fun ensureMinBusyDuration(startMs: Long, minDurationMs: Long) {
    val elapsed = monotonicNowMs() - startMs
    val remaining = (minDurationMs - elapsed).coerceIn(0L, minDurationMs)
    if (remaining > 0L) {
        delay(remaining)
    }
}
