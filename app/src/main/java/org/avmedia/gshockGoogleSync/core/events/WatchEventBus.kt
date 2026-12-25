package org.avmedia.gshockGoogleSync.core.events

import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import org.avmedia.gshockGoogleSync.utils.subscribeToProgressEvents
import org.avmedia.gshockapi.EventAction
import org.avmedia.gshockapi.ProgressEvents
import javax.inject.Inject
import javax.inject.Singleton

data class WatchEvent(
    val name: String,
    val payload: Any? = null,
)

/**
 * Flow-based adapter over GShockAPI's global [ProgressEvents] pub/sub bus.
 *
 * ViewModels inject this interface instead of subscribing to [ProgressEvents]
 * directly, giving each subscription a unique ID, automatic lifecycle cleanup
 * when the collecting coroutine scope cancels, and easy faking in unit tests.
 */
interface WatchEventBus {
    fun observe(vararg eventNames: String): Flow<WatchEvent>
    fun emit(name: String, payload: Any? = null)
}

@Singleton
class ProgressEventsWatchEventBus @Inject constructor() : WatchEventBus {
    override fun observe(vararg eventNames: String): Flow<WatchEvent> = callbackFlow {
        val actions = eventNames.map { eventName ->
            EventAction(eventName) {
                trySend(WatchEvent(name = eventName, payload = ProgressEvents.getPayload(eventName)))
            }
        }.toTypedArray()

        val subscriptionName = subscribeToProgressEvents("WatchEventBus", actions)
        awaitClose {
            ProgressEvents.subscriber.stop(subscriptionName)
        }
    }

    override fun emit(name: String, payload: Any?) {
        if (payload != null) {
            ProgressEvents.onNext(name, payload)
        } else {
            ProgressEvents.onNext(name)
        }
    }
}
