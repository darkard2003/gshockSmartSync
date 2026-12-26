package org.avmedia.gshockGoogleSync.ui.events

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.avmedia.gshockGoogleSync.di.GShockRepository
import org.avmedia.gshockGoogleSync.scratchpad.EventStorage
import org.avmedia.gshockGoogleSync.ActionContainer
import org.avmedia.gshockGoogleSync.core.ui.ensureMinBusyDuration
import org.avmedia.gshockGoogleSync.core.ui.monotonicNowMs
import org.avmedia.gshockGoogleSync.session.ChangeTracker
import org.avmedia.gshockGoogleSync.session.ComponentId
import org.avmedia.gshockGoogleSync.session.SessionManager
import org.avmedia.gshockGoogleSync.ui.common.AppSnackbar
import org.avmedia.gshockapi.EventAction
import org.avmedia.gshockapi.ProgressEvents
import org.avmedia.gshockapi.model.Event
import org.avmedia.gshockapi.model.RepeatPeriod
import timber.log.Timber
import javax.inject.Inject

@HiltViewModel
class EventViewModel @Inject constructor(
    private val api: GShockRepository,
    private val calendarEvents: CalendarEvents,
    private val eventStorage: EventStorage,
    private val actionContainer: ActionContainer,
    private val sessionManager: SessionManager,
    @param:ApplicationContext private val appContext: Context,
) : ViewModel() {

    private val _events = MutableStateFlow<List<Event>>(emptyList())
    val events: StateFlow<List<Event>> = _events

    // Compares the reminders with the ones last read from, or sent to, the watch.
    private val changes = ChangeTracker<List<Event>>(ComponentId.EVENTS, sessionManager)

    /** True while the reminders differ from what is on the watch. */
    val isModified: StateFlow<Boolean> = sessionManager.isPendingSaveFlow(ComponentId.EVENTS)
        .stateIn(viewModelScope, SharingStarted.Eagerly, sessionManager.isPendingSave(ComponentId.EVENTS))

    private val _isSending = MutableStateFlow(false)
    val isSending: StateFlow<Boolean> = _isSending

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading

    private val _isManualMode = MutableStateFlow(eventStorage.isManualMode())
    val isManualMode: StateFlow<Boolean> = _isManualMode

    private var loadEventsJob: Job? = null
    private var loadSeq: Int = 0
    private var lastSelfSendAtMs: Long = 0L
    private var initialized: Boolean = false

    init {
        refreshState()
        listenForUpdateRequest()
        refreshOnSetupComplete()
    }

    /** Reloads when a connection finishes setup after this ViewModel was created. */
    private fun refreshOnSetupComplete() {
        viewModelScope.launch {
            sessionManager.sessionState
                .map { it.isSetupComplete }
                .distinctUntilChanged()
                .drop(1)
                .filter { it }
                .collect {
                    if (!_isManualMode.value) // We are refreshing on new Calendar Events only, not in Manual mode
                        refreshState()
                }
        }
    }

    private fun refreshState() {
        viewModelScope.launch {
            runCatching {
                eventStorage.load()
                _isManualMode.value = eventStorage.isManualMode()
                initialized = true
                loadEvents()
            }.onFailure {
                Timber.e(it, "Failed to refresh state")
                if (loadSeq == 0) {
                    _isLoading.value = false
                }
            }
        }
    }

    /** Re-reads the events, unless the user has edits that are not yet sent to the watch. */
    fun loadEventsUnlessModified() {
        if (initialized && !_isLoading.value && !sessionManager.isPendingSave(ComponentId.EVENTS)) {
            loadEvents()
        }
    }

    /**
     * Events read from the calendar always come back with their default enabled flag. For events
     * we already have, keep the flag as it currently is, so a re-read doesn't undo the user's
     * choices.
     */
    private fun keepEnabledFlags(fresh: List<Event>): List<Event> {
        val known = _events.value.associate { it.copy(enabled = false) to it.enabled }
        var enabledCount = 0
        return fresh.map { event ->
            val desired = known[event.copy(enabled = false)] ?: event.enabled
            val allowed = desired && enabledCount < EventsModel.MAX_REMINDERS
            if (allowed) enabledCount++
            if (event.enabled == allowed) event else event.copy(enabled = allowed)
        }
    }

    fun loadEvents() {
        val seq = ++loadSeq
        loadEventsJob?.cancel()
        loadEventsJob = viewModelScope.launch {
            _isLoading.value = true
            try {
                runCatching {
                    if (_isManualMode.value) {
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
                        _events.value = loadedEvents
                        EventsModel.refresh(ArrayList(loadedEvents))
                        changes.setBaseline(loadedEvents.toList(), loadedEvents)
                    } else {
                        val freshCalendarEvents = withContext(Dispatchers.IO) {
                            calendarEvents.getEventsFromCalendar()
                        }
                        val loadedEvents = keepEnabledFlags(freshCalendarEvents)
                        _events.value = loadedEvents
                        EventsModel.refresh(ArrayList(loadedEvents))
                        changes.setBaseline(loadedEvents.toList(), loadedEvents)
                    }
                }.onFailure {
                    if (it !is kotlinx.coroutines.CancellationException) {
                        AppSnackbar("Error: ${it.message}")
                    }
                }
            } finally {
                if (seq == loadSeq) {
                    _isLoading.value = false
                }
            }
        }
    }

    fun toggleManualMode(enabled: Boolean) {
        if (enabled == _isManualMode.value) return
        viewModelScope.launch {
            _isManualMode.value = enabled
            _events.value = emptyList()
            eventStorage.setManualMode(enabled)
            eventStorage.save()
            loadEvents()
        }
    }

    fun updateEvent(index: Int, event: Event) {
        _events.value = _events.value.toMutableList().apply {
            this[index] = event
        }
        EventsModel.refresh(ArrayList(_events.value))
        changes.update(_events.value)
    }

    fun toggleEvents(index: Int, isEnabled: Boolean) {
        _events.value = _events.value.toMutableList().apply {
            this[index] = this[index].copy(enabled = isEnabled)
        }
        EventsModel.refresh(ArrayList(_events.value))
        changes.update(_events.value)
    }

    private var eventSubscription: AutoCloseable? = null

    override fun onCleared() {
        eventSubscription?.close()
    }

    private fun listenForUpdateRequest() {
        val eventActions = arrayOf(
            EventAction("CalendarUpdated") {
                if (!_isManualMode.value) {
                    Timber.d("CalendarUpdated, events: ${EventsModel.events.size}")
                    @Suppress("UNCHECKED_CAST")
                    val newEvents =
                        keepEnabledFlags(ProgressEvents.getPayload("CalendarUpdated") as List<Event>)
                    _events.value = newEvents
                    EventsModel.refresh(ArrayList(newEvents))
                    // Unsent edits were carried over, so compare with the old baseline.
                    changes.update(newEvents)
                }
            },
            EventAction("EventsUpdated") {
                val recentlySent = _isSending.value || (System.currentTimeMillis() - lastSelfSendAtMs) < 1_000L
                @Suppress("UNCHECKED_CAST")
                val payload = ProgressEvents.getPayload("EventsUpdated") as? List<Event>
                if (_isManualMode.value && payload != null) {
                    _events.value = payload
                    EventsModel.refresh(ArrayList(payload))
                    changes.setBaseline(payload.toList(), payload)
                } else if (!recentlySent) {
                    loadEvents()
                }
            }
        )

        eventSubscription = ProgressEvents.subscribe(eventActions)
    }

    fun sendEventsToWatch() {
        viewModelScope.launch {
            if (_isSending.value) return@launch

            val setEventsAction =
                actionContainer.getAction(ActionContainer.SetEventsAction::class.java)
            if (!setEventsAction.shouldRun(ActionContainer.RunEnvironment.DIRECT_INVOCATION)) {
                return@launch
            }
            val startMs = monotonicNowMs()
            lastSelfSendAtMs = System.currentTimeMillis()
            _isSending.value = true
            try {
                // Disable the Send button right away; it is re-enabled below only if the send fails.
                val sent = _events.value
                val previousBaseline = changes.baseline()
                changes.setBaseline(sent, sent)
                if (!setEventsAction.runWithEvents(appContext, sent)) {
                    changes.setBaseline(previousBaseline, _events.value)
                }
                ensureMinBusyDuration(startMs, 1_100L)
            } finally {
                lastSelfSendAtMs = System.currentTimeMillis()
                _isSending.value = false
            }
        }
    }
}