package org.avmedia.gshockGoogleSync.ui.events

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.avmedia.gshockGoogleSync.core.events.WatchEventBus
import org.avmedia.gshockGoogleSync.core.ui.UiEffect
import org.avmedia.gshockGoogleSync.core.ui.ensureMinBusyDuration
import org.avmedia.gshockGoogleSync.data.repository.GShockRepository
import org.avmedia.gshockGoogleSync.scratchpad.EventStorage
import org.avmedia.gshockGoogleSync.ui.actions.ActionContainer
import org.avmedia.gshockapi.model.Event
import org.avmedia.gshockapi.model.RepeatPeriod
import timber.log.Timber
import javax.inject.Inject

@Immutable
data class EventsUiState(
    val events: List<Event> = emptyList(),
    val isManualMode: Boolean = false,
    val maxReminders: Int = EventsModel.MAX_REMINDERS,
    val isLoading: Boolean = true,
    val isSending: Boolean = false,
) {
    val enabledCount: Int get() = events.count { it.enabled }
    val isBusy: Boolean get() = isLoading || isSending
}

sealed interface EventIntent {
    data object LoadEvents : EventIntent
    data class ToggleManualMode(val enabled: Boolean) : EventIntent
    data class ToggleEvent(val index: Int, val enabled: Boolean) : EventIntent
    data class UpdateEvent(val index: Int, val event: Event) : EventIntent
    data object SendToWatch : EventIntent
}

@HiltViewModel
class EventViewModel @Inject constructor(
    private val api: GShockRepository,
    private val calendarEvents: CalendarEvents,
    private val eventStorage: EventStorage,
    private val actionContainer: ActionContainer,
    private val watchEventBus: WatchEventBus,
    @param:ApplicationContext private val appContext: Context,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        EventsUiState(isManualMode = eventStorage.isManualMode())
    )
    val uiState: StateFlow<EventsUiState> = _uiState.asStateFlow()

    private val _effects = Channel<UiEffect>(Channel.BUFFERED)
    val effects: Flow<UiEffect> = _effects.receiveAsFlow()

    private var loadEventsJob: Job? = null
    private var loadSeq: Int = 0
    private var lastSelfSendAtMs: Long = 0L

    init {
        refreshState()
        observeEvents()
    }

    fun onIntent(intent: EventIntent) {
        when (intent) {
            EventIntent.LoadEvents -> loadEvents()
            is EventIntent.ToggleManualMode -> toggleManualMode(intent.enabled)
            is EventIntent.ToggleEvent -> toggleEvents(intent.index, intent.enabled)
            is EventIntent.UpdateEvent -> updateEvent(intent.index, intent.event)
            EventIntent.SendToWatch -> sendEventsToWatch()
        }
    }

    private fun refreshState() {
        viewModelScope.launch {
            runCatching {
                eventStorage.load()
                _uiState.update { it.copy(isManualMode = eventStorage.isManualMode()) }
                loadEvents()
            }.onFailure {
                Timber.e(it, "Failed to refresh state")
            }
        }
    }

    private fun loadEvents() {
        val seq = ++loadSeq
        loadEventsJob?.cancel()
        loadEventsJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            try {
                runCatching {
                    if (_uiState.value.isManualMode) {
                        val loadedEvents = api.getEventsFromWatch()
                            .take(EventsModel.MAX_REMINDERS)
                            .toMutableList()

                        while (loadedEvents.size < EventsModel.MAX_REMINDERS) {
                            loadedEvents.add(
                                Event(
                                    "",
                                    EventsModel.createEventDate(
                                        System.currentTimeMillis(),
                                        java.time.ZoneId.systemDefault()
                                    ),
                                    null,
                                    repeatPeriod = RepeatPeriod.NEVER,
                                    daysOfWeek = null,
                                    enabled = false,
                                    incompatible = false
                                )
                            )
                        }
                        _uiState.update { it.copy(events = loadedEvents) }
                        EventsModel.refresh(ArrayList(loadedEvents))
                    } else {
                        val loadedEvents = calendarEvents.getEventsFromCalendar()
                            .take(EventsModel.MAX_REMINDERS)
                        _uiState.update { it.copy(events = loadedEvents) }
                        EventsModel.refresh(ArrayList(loadedEvents))
                    }
                }.onFailure {
                    if (it !is CancellationException) {
                        _effects.trySend(UiEffect.ShowSnackbar("Error: ${it.message}"))
                    }
                }
            } finally {
                if (seq == loadSeq) {
                    _uiState.update { it.copy(isLoading = false) }
                }
            }
        }
    }

    private fun toggleManualMode(enabled: Boolean) {
        viewModelScope.launch {
            _uiState.update { it.copy(isManualMode = enabled) }
            eventStorage.setManualMode(enabled)
            eventStorage.save()
            loadEvents()
        }
    }

    private fun updateEvent(index: Int, event: Event) {
        _uiState.update { current ->
            val updated = current.events.toMutableList().apply {
                if (index in indices) this[index] = event
            }
            EventsModel.refresh(ArrayList(updated))
            current.copy(events = updated)
        }
    }

    private fun toggleEvents(index: Int, isEnabled: Boolean) {
        _uiState.update { current ->
            val updated = current.events.toMutableList().apply {
                if (index in indices) this[index] = this[index].copy(enabled = isEnabled)
            }
            EventsModel.refresh(ArrayList(updated))
            current.copy(events = updated)
        }
    }

    private fun observeEvents() {
        watchEventBus.observe("CalendarUpdated", "EventsUpdated", "DeviceName", "ConnectionSetupComplete")
            .onEach { event ->
                when (event.name) {
                    "CalendarUpdated" -> {
                        if (!_uiState.value.isManualMode) {
                            Timber.d("CalendarUpdated, events: ${EventsModel.events.size}")
                            @Suppress("UNCHECKED_CAST")
                            val newEvents = event.payload as? List<Event> ?: return@onEach
                            _uiState.update { it.copy(events = newEvents) }
                            EventsModel.refresh(ArrayList(newEvents))
                        }
                    }

                    "EventsUpdated" -> {
                        val recentlySent = _uiState.value.isSending ||
                            (System.currentTimeMillis() - lastSelfSendAtMs) < 1_000L
                        if (!recentlySent) {
                            loadEvents()
                        }
                    }

                    "DeviceName", "ConnectionSetupComplete" -> {
                        if (!_uiState.value.isManualMode) {
                            refreshState()
                        }
                    }
                }
            }
            .launchIn(viewModelScope)
    }

    private fun sendEventsToWatch() {
        if (_uiState.value.isSending) return
        viewModelScope.launch {
            val startMs = System.currentTimeMillis()
            lastSelfSendAtMs = startMs
            _uiState.update { it.copy(isSending = true) }
            try {
                val setEventsAction =
                    actionContainer.getAction(ActionContainer.SetEventsAction::class.java)
                if (!setEventsAction.shouldRun(ActionContainer.RunEnvironment.DIRECT_INVOCATION)) {
                    return@launch
                }
                setEventsAction.runWithEvents(appContext, _uiState.value.events)
                ensureMinBusyDuration(startMs, 1_100L)
            } finally {
                lastSelfSendAtMs = System.currentTimeMillis()
                _uiState.update { it.copy(isSending = false) }
            }
        }
    }
}
