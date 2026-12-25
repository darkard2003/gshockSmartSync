package org.avmedia.gshockGoogleSync.core.events

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.filter

class FakeWatchEventBus : WatchEventBus {
    private val events = MutableSharedFlow<WatchEvent>(extraBufferCapacity = 32)
    val emittedEvents = mutableListOf<WatchEvent>()

    override fun observe(vararg eventNames: String): Flow<WatchEvent> {
        val filterSet = eventNames.toSet()
        return events.filter { it.name in filterSet }
    }

    override fun emit(name: String, payload: Any?) {
        val event = WatchEvent(name = name, payload = payload)
        emittedEvents.add(event)
        events.tryEmit(event)
    }
}
