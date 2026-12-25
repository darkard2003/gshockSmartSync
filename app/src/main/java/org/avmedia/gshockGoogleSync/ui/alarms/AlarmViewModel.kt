package org.avmedia.gshockGoogleSync.ui.alarms

import android.content.Context
import android.content.Intent
import android.provider.AlarmClock
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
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
import org.avmedia.gshockGoogleSync.scratchpad.AlarmNameStorage
import org.avmedia.gshockGoogleSync.ui.actions.ActionContainer
import org.avmedia.gshockGoogleSync.ui.common.IWatchFeatureManager
import org.avmedia.gshockapi.model.Alarm
import java.util.Calendar
import javax.inject.Inject

@Immutable
data class AlarmsUiState(
    val alarms: List<Alarm> = emptyList(),
    val isHourlyChimeEnabled: Boolean = false,
    val isChimeSupported: Boolean = false,
    val isLoading: Boolean = true,
    val isSendingToWatch: Boolean = false,
    val isSendingToPhone: Boolean = false,
) {
    val isBusy: Boolean
        get() = isLoading || isSendingToWatch || isSendingToPhone
}

sealed interface AlarmIntent {
    data class ToggleAlarm(val index: Int, val enabled: Boolean) : AlarmIntent
    data class ChangeTime(val index: Int, val hours: Int, val minutes: Int) : AlarmIntent
    data class ToggleHourlyChime(val enabled: Boolean) : AlarmIntent
    data object SendToPhone : AlarmIntent
    data object SendToWatch : AlarmIntent
}

@HiltViewModel
class AlarmViewModel @Inject constructor(
    private val api: GShockRepository,
    private val alarmNameStorage: AlarmNameStorage,
    private val watchFeatureManager: IWatchFeatureManager,
    private val actionContainer: ActionContainer,
    private val watchEventBus: WatchEventBus,
    @param:ApplicationContext private val appContext: Context,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        AlarmsUiState(isChimeSupported = watchFeatureManager.isFeatureSupported("alarms.chime"))
    )
    val uiState: StateFlow<AlarmsUiState> = _uiState.asStateFlow()

    private val _effects = Channel<UiEffect>(Channel.BUFFERED)
    val effects: Flow<UiEffect> = _effects.receiveAsFlow()

    private var loadSeq: Int = 0
    private var lastSelfSendAtMs: Long = 0L

    init {
        loadAlarms()
        observeEvents()
    }

    private fun observeEvents() {
        watchEventBus.observe("AlarmsUpdated")
            .onEach {
                val recentlySent = _uiState.value.isSendingToWatch ||
                    (System.currentTimeMillis() - lastSelfSendAtMs) < 1_000L
                if (recentlySent) return@onEach
                loadAlarms()
            }
            .launchIn(viewModelScope)
    }

    fun onIntent(intent: AlarmIntent) {
        when (intent) {
            is AlarmIntent.ToggleAlarm -> toggleAlarm(intent.index, intent.enabled)
            is AlarmIntent.ChangeTime -> onTimeChanged(intent.index, intent.hours, intent.minutes)
            is AlarmIntent.ToggleHourlyChime -> toggleHourlyChime(intent.enabled)
            AlarmIntent.SendToPhone -> sendAlarmsToPhone()
            AlarmIntent.SendToWatch -> sendAlarmsToWatch()
        }
    }

    private fun loadAlarms() = viewModelScope.launch {
        fetchAndApplyAlarms()
    }

    private suspend fun fetchAndApplyAlarms() {
        val seq = ++loadSeq
        _uiState.update { it.copy(isLoading = true) }
        try {
            runCatching {
                alarmNameStorage.load()

                val alarmsFromWatch = api.getAlarms()
                    .take(watchFeatureManager.getAlarmCount())
                    .mapIndexed { index, alarm ->
                        val name = alarmNameStorage.get(index)
                        alarm.copy(name = name)
                    }

                val chimeSupported = watchFeatureManager.isFeatureSupported("alarms.chime")
                val newAlarms = if (chimeSupported) {
                    val settings = api.getSettings()
                    alarmsFromWatch.mapIndexed { index, alarm ->
                        if (index == 0) alarm.copy(hasHourlyChime = settings.hourlyChime)
                        else alarm
                    }
                } else {
                    alarmsFromWatch
                }

                _uiState.update { current ->
                    current.copy(
                        alarms = newAlarms,
                        isHourlyChimeEnabled = newAlarms.getOrNull(0)?.hasHourlyChime ?: false,
                        isChimeSupported = chimeSupported,
                    )
                }
                watchEventBus.emit("Alarms Loaded")
            }.onFailure {
                watchEventBus.emit("Error")
            }
        } finally {
            if (seq == loadSeq) {
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    private fun updateAlarm(index: Int, transform: (Alarm) -> Alarm) {
        _uiState.update { current ->
            val updatedList = current.alarms.mapIndexed { i, alarm ->
                if (i == index) transform(alarm) else alarm
            }
            current.copy(
                alarms = updatedList,
                isHourlyChimeEnabled = updatedList.getOrNull(0)?.hasHourlyChime ?: current.isHourlyChimeEnabled,
            )
        }
    }

    private fun toggleAlarm(index: Int, isEnabled: Boolean) =
        updateAlarm(index) { it.copy(enabled = isEnabled) }

    private fun onTimeChanged(index: Int, hours: Int, minutes: Int) =
        updateAlarm(index) { it.copy(hour = hours, minute = minutes, name = null) }

    private fun toggleHourlyChime(enabled: Boolean) =
        updateAlarm(0) { it.copy(hasHourlyChime = enabled) }

    private fun sendAlarmsToWatch() {
        if (_uiState.value.isSendingToWatch) return
        viewModelScope.launch {
            val startMs = System.currentTimeMillis()
            lastSelfSendAtMs = startMs
            _uiState.update { it.copy(isSendingToWatch = true) }
            try {
                val currentState = _uiState.value
                val alarmsToSend = currentState.alarms.map { alarm ->
                    if (alarm.name == null) alarm.copy(name = "") else alarm
                }

                val setAlarmAction = actionContainer.getAction(ActionContainer.SetAlarmAction::class.java)
                if (!setAlarmAction.shouldRun(ActionContainer.RunEnvironment.DIRECT_INVOCATION)) {
                    return@launch
                }

                setAlarmAction.runWithAlarms(appContext, alarmsToSend)

                if (watchFeatureManager.isFeatureSupported("alarms.chime")) {
                    runCatching {
                        val chimeSetting = alarmsToSend.getOrNull(0)?.hasHourlyChime ?: false
                        api.setSettings(api.getSettings().copy(hourlyChime = chimeSetting))
                    }.onFailure {
                        watchEventBus.emit("Error", it.message ?: "")
                    }
                }
                ensureMinBusyDuration(startMs, 750L)
            } finally {
                lastSelfSendAtMs = System.currentTimeMillis()
                _uiState.update { it.copy(isSendingToWatch = false) }
            }
        }
    }

    private fun sendAlarmsToPhone() {
        if (_uiState.value.isSendingToPhone) return
        val days = arrayListOf(
            Calendar.MONDAY, Calendar.TUESDAY, Calendar.WEDNESDAY,
            Calendar.THURSDAY, Calendar.FRIDAY, Calendar.SATURDAY, Calendar.SUNDAY
        )

        viewModelScope.launch {
            _uiState.update { it.copy(isSendingToPhone = true) }
            try {
                _uiState.value.alarms
                    .filter { it.enabled }
                    .forEach { alarm ->
                        val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
                            putExtra(AlarmClock.EXTRA_MESSAGE, alarm.name)
                            putExtra(AlarmClock.EXTRA_HOUR, alarm.hour)
                            putExtra(AlarmClock.EXTRA_MINUTES, alarm.minute)
                            putExtra(AlarmClock.EXTRA_ALARM_SEARCH_MODE, AlarmClock.ALARM_SEARCH_MODE_TIME)
                            putExtra(AlarmClock.EXTRA_DAYS, days)
                            putExtra(AlarmClock.EXTRA_SKIP_UI, true)
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }

                        api.preventReconnection()
                        appContext.startActivity(intent)
                        delay(kotlin.time.Duration.parse("1s"))
                    }
            } finally {
                _uiState.update { it.copy(isSendingToPhone = false) }
            }
        }
    }
}
