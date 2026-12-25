package org.avmedia.gshockGoogleSync.core.ui

import kotlinx.coroutines.delay

/**
 * Ensures non-suspending / fire-and-forget BLE writes keep loading indicators
 * and disabled controls visible for at least [minDurationMs] so feedback
 * actually renders and prevents rapid duplicate taps during transmission.
 */
suspend fun ensureMinBusyDuration(startMs: Long, minDurationMs: Long) {
    val elapsed = System.currentTimeMillis() - startMs
    val remaining = minDurationMs - elapsed
    if (remaining > 0L) {
        delay(remaining)
    }
}
