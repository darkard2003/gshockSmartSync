package org.avmedia.gshockGoogleSync.ui.time

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.avmedia.gshockGoogleSync.R
import org.avmedia.gshockGoogleSync.core.events.WatchEventBus
import org.avmedia.gshockGoogleSync.core.ui.UiEffect
import org.avmedia.gshockGoogleSync.core.ui.ensureMinBusyDuration
import org.avmedia.gshockGoogleSync.data.repository.GShockRepository
import org.avmedia.gshockGoogleSync.scratchpad.ScratchpadSteps
import org.avmedia.gshockGoogleSync.scratchpad.TimeSettingsStorage
import org.avmedia.gshockGoogleSync.ui.actions.ActionContainer
import org.avmedia.gshockGoogleSync.ui.actions.WatchTimeUpdater
import org.avmedia.gshockGoogleSync.ui.common.IWatchFeatureManager
import org.avmedia.gshockGoogleSync.utils.LocalDataStorage
import org.avmedia.gshockGoogleSync.voice.VoiceCommandManager
import org.avmedia.gshockGoogleSync.voice.VoiceDispatcher
import org.avmedia.gshockGoogleSync.voice.VoiceSpeechFeedback
import org.avmedia.gshockapi.WatchInfo
import org.avmedia.gshockapi.model.StepCounterData
import javax.inject.Inject
import kotlin.random.Random

enum class StepDataOption {
    TODAY, HOURLY, DAILY
}

@Immutable
data class TimeState(
    val timer: Int = 0,
    val homeTime: String = "",
    val batteryLevel: Int = 0,
    val temperature: Int = 0,
    val watchName: String = "",
    val timeZoneOption: TimeSettingsStorage.TimeZoneOption = TimeSettingsStorage.TimeZoneOption.SYSTEM,
    val timeOffset: Long = 0L,
    val stepCounterData: StepCounterData = StepCounterData.unavailable(),
    val selectedStepDataOption: StepDataOption = StepDataOption.TODAY,
    val stepGoal: Int = 10000,
    val weight: Int = 700, // 100g units
    val calories: Float = 0f,
    val distanceKm: Float = 0f,
    val isListening: Boolean = false,
    val isVoiceCommandSupported: Boolean = false,
    val isVoiceVerbose: Boolean = true,
    val isLoading: Boolean = true,
    val isSendingTime: Boolean = false,
    val isSendingTimer: Boolean = false,
    val isClearingSteps: Boolean = false,
) {
    val isBusy: Boolean
        get() = isLoading || isSendingTime || isSendingTimer || isClearingSteps
}

sealed interface TimeAction {
    data class SetTimer(val hours: Int, val minutes: Int, val seconds: Int) : TimeAction
    data class UpdateTimer(val timeMs: Int) : TimeAction
    data object SendTimeToWatch : TimeAction
    data object RefreshState : TimeAction
    data class SetTimeZoneOption(val option: TimeSettingsStorage.TimeZoneOption) : TimeAction
    data class SetStepDataOption(val option: StepDataOption) : TimeAction
    data class SetStepGoal(val goal: Int) : TimeAction
    data class SetWeight(val weight: Int) : TimeAction
    data object ClearStepHistory : TimeAction
    data class SetVoiceVerbose(val enabled: Boolean) : TimeAction
    data object StartVoiceCommand : TimeAction
}

@HiltViewModel
class TimeViewModel @Inject constructor(
    private val api: GShockRepository,
    private val timeSettingsStorage: TimeSettingsStorage,
    private val scratchpadSteps: ScratchpadSteps,
    private val watchTimeUpdater: WatchTimeUpdater,
    private val watchFeatureManager: IWatchFeatureManager,
    private val voiceCommandManager: VoiceCommandManager,
    private val voiceDispatcher: VoiceDispatcher,
    private val voiceSpeechFeedback: VoiceSpeechFeedback,
    private val actionContainer: ActionContainer,
    private val watchEventBus: WatchEventBus,
    @param:ApplicationContext private val appContext: Context
) : ViewModel() {

    private val _state = MutableStateFlow(TimeState())
    val state = _state.asStateFlow()

    private val _effects = Channel<UiEffect>(Channel.BUFFERED)
    val effects: Flow<UiEffect> = _effects.receiveAsFlow()

    private var saveJob: Job? = null
    private var stepPollJob: Job? = null
    private var refreshSeq: Int = 0
    private var lastSelfTimerSendAtMs: Long = 0L

    init {
        refreshState()
        observeEvents()

        if (WatchInfo.hasStepCounter || WatchInfo.hasStepCounterMock) {
            startStepCounterPolling()
        }
    }

    private fun observeEvents() {
        watchEventBus.observe("TimerUpdated")
            .onEach {
                val recentlySent = _state.value.isSendingTimer ||
                    (System.currentTimeMillis() - lastSelfTimerSendAtMs) < 1_000L
                if (recentlySent) return@onEach
                refreshTimerAfterExternalWrite()
            }
            .launchIn(viewModelScope)
    }

    private suspend fun refreshTimerAfterExternalWrite(
        maxAttempts: Int = 3,
        retryDelayMs: Long = 500
    ) {
        val before = _state.value.timer
        repeat(maxAttempts) {
            delay(kotlin.time.Duration.parse("${retryDelayMs}ms"))
            val timer = api.getTimer()
            if (timer != before) {
                _state.update { it.copy(timer = timer) }
                return
            }
        }
    }

    fun onAction(action: TimeAction) {
        when (action) {
            is TimeAction.SetTimer -> {
                _state.update {
                    it.copy(timer = (action.hours * 3600) + (action.minutes * 60) + action.seconds)
                }
            }

            is TimeAction.UpdateTimer -> {
                if (_state.value.isSendingTimer) return
                viewModelScope.launch {
                    val startMs = System.currentTimeMillis()
                    lastSelfTimerSendAtMs = startMs
                    _state.update { it.copy(isSendingTimer = true) }
                    try {
                        val setTimerAction =
                            actionContainer.getAction(ActionContainer.SetTimerAction::class.java)
                        if (setTimerAction.shouldRun(ActionContainer.RunEnvironment.DIRECT_INVOCATION)) {
                            setTimerAction.runWithTimer(appContext, action.timeMs)
                        }
                        ensureMinBusyDuration(startMs, 750L)
                    } finally {
                        lastSelfTimerSendAtMs = System.currentTimeMillis()
                        _state.update { it.copy(isSendingTimer = false) }
                    }
                }
            }

            TimeAction.SendTimeToWatch -> {
                if (_state.value.isSendingTime) return
                viewModelScope.launch {
                    val startMs = System.currentTimeMillis()
                    _state.update { it.copy(isSendingTime = true) }
                    try {
                        runCatching {
                            _effects.trySend(
                                UiEffect.ShowSnackbar(appContext.getString(R.string.sending_time_to_watch))
                            )
                            watchTimeUpdater.updateTime()
                            _effects.trySend(
                                UiEffect.ShowSnackbar(appContext.getString(R.string.time_set))
                            )
                            refreshState()
                        }.onFailure { e ->
                            _effects.trySend(UiEffect.ShowSnackbar(e.message ?: "Api Error"))
                        }
                        ensureMinBusyDuration(startMs, 500L)
                    } finally {
                        _state.update { it.copy(isSendingTime = false) }
                    }
                }
            }

            TimeAction.RefreshState -> refreshState()

            is TimeAction.SetStepDataOption -> {
                _state.update { it.copy(selectedStepDataOption = action.option) }
            }

            is TimeAction.SetTimeZoneOption -> {
                val offset = calculateOffset(action.option)
                _state.update {
                    it.copy(timeZoneOption = action.option, timeOffset = offset)
                }
                timeSettingsStorage.setTimeZoneOption(action.option)

                saveJob?.cancel()
                saveJob = viewModelScope.launch {
                    delay(0)
                    timeSettingsStorage.save()
                    saveJob = null
                }
            }

            is TimeAction.SetVoiceVerbose -> {
                _state.update { it.copy(isVoiceVerbose = action.enabled) }
                viewModelScope.launch {
                    LocalDataStorage.setVoiceVerbose(appContext, action.enabled)
                }
            }

            TimeAction.StartVoiceCommand -> {
                if (voiceCommandManager.isRecognitionAvailable()) {
                    _state.update { it.copy(isListening = true) }

                    val startListening = {
                        viewModelScope.launch {
                            delay(100)
                            voiceCommandManager.startListening(
                                onResult = { text ->
                                    _state.update { it.copy(isListening = false) }
                                    voiceDispatcher.dispatch(text)
                                },
                                onError = { error ->
                                    _state.update { it.copy(isListening = false) }
                                    _effects.trySend(UiEffect.ShowSnackbar(error))
                                }
                            )
                        }
                    }

                    if (_state.value.isVoiceVerbose) {
                        voiceSpeechFeedback.speak("Tell me what to do or say 'Help'") {
                            startListening()
                        }
                    } else {
                        startListening()
                    }
                } else {
                    _effects.trySend(
                        UiEffect.ShowSnackbar(appContext.getString(R.string.voice_recognition_unavailable))
                    )
                }
            }

            is TimeAction.SetStepGoal -> {
                _state.update { it.copy(stepGoal = action.goal) }
                viewModelScope.launch {
                    scratchpadSteps.setStepGoal(action.goal)
                    scratchpadSteps.save()
                }
            }

            is TimeAction.SetWeight -> {
                val (distanceKm, calories) = calculateMetrics(_state.value.stepCounterData, action.weight)
                _state.update {
                    it.copy(
                        weight = action.weight,
                        distanceKm = distanceKm,
                        calories = calories
                    )
                }
                viewModelScope.launch {
                    scratchpadSteps.setWeight(action.weight)
                    scratchpadSteps.save()
                }
            }

            TimeAction.ClearStepHistory -> {
                if (_state.value.isClearingSteps) return
                viewModelScope.launch {
                    val startMs = System.currentTimeMillis()
                    _state.update { it.copy(isClearingSteps = true) }
                    try {
                        val clearAction =
                            actionContainer.getAction(ActionContainer.ClearStepHistoryAction::class.java)
                        if (!clearAction.shouldRun(ActionContainer.RunEnvironment.DIRECT_INVOCATION)) {
                            return@launch
                        }

                        clearAction.runAndGetFreshData()
                            .onSuccess { stepData ->
                                val (distanceKm, calories) = calculateMetrics(stepData, _state.value.weight)
                                _state.update {
                                    it.copy(
                                        stepCounterData = stepData,
                                        distanceKm = distanceKm,
                                        calories = calories
                                    )
                                }
                            }
                            .onFailure { e ->
                                _effects.trySend(UiEffect.ShowSnackbar(e.message ?: "Api Error"))
                            }
                        ensureMinBusyDuration(startMs, 500L)
                    } finally {
                        _state.update { it.copy(isClearingSteps = false) }
                    }
                }
            }
        }
    }

    private fun calculateMetrics(stepData: StepCounterData, weight100g: Int): Pair<Float, Float> {
        val strideM = 0.76f
        val steps = stepData.currentDaySteps ?: 0

        val dm = stepData.distanceMeters
        val distanceKm = if (dm != null && dm > 0) {
            dm.toFloat() / 1000f
        } else {
            (steps * strideM) / 1000f
        }

        val weightKg = weight100g / 10f
        val calories = distanceKm * weightKg * 1.036f
        return Pair(distanceKm, calories)
    }

    private fun startStepCounterPolling() {
        stepPollJob?.cancel()
        stepPollJob = viewModelScope.launch {
            while (isActive) {
                delay(3000)
                if (watchFeatureManager.isFeatureSupported("time.step_counter")) {
                    runCatching {
                        val stepData = if (WatchInfo.hasStepCounterMock) {
                            generateMockStepData()
                        } else {
                            api.getStepCount()
                        }
                        _state.update { it.copy(stepCounterData = stepData) }
                    }
                }
            }
        }
    }

    private fun calculateOffset(option: TimeSettingsStorage.TimeZoneOption): Long {
        return SolarTimeHelper.calculateTimeOffset(appContext, option)
    }

    override fun onCleared() {
        stepPollJob?.cancel()
        saveJob?.cancel()
        super.onCleared()
    }

    private fun refreshState() {
        val seq = ++refreshSeq
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true) }
            try {
                runCatching {
                    timeSettingsStorage.load()
                    val option = timeSettingsStorage.getTimeZoneOption()
                    val offset = calculateOffset(option)

                    val weight = scratchpadSteps.getWeight()
                    val stepCounterData = if (watchFeatureManager.isFeatureSupported("time.step_counter")) {
                        if (WatchInfo.hasStepCounterMock) {
                            generateMockStepData()
                        } else {
                            api.getStepCount()
                        }
                    } else StepCounterData.unavailable()

                    val (distanceKm, calories) = calculateMetrics(stepCounterData, weight)

                    val timer = api.getTimer()
                    val homeTime = if (watchFeatureManager.isFeatureSupported("time.home_time")) api.getHomeTime() else ""
                    val batteryLevel = api.getBatteryLevel()
                    val temperature = api.getWatchTemperature()
                    val watchName = api.getWatchName()
                    val stepGoal = scratchpadSteps.getStepGoal()
                    val isVoiceSupported = voiceCommandManager.isRecognitionAvailable()
                    val isVoiceVerbose = LocalDataStorage.getVoiceVerbose(appContext)

                    _state.update { current ->
                        current.copy(
                            timer = timer,
                            homeTime = homeTime,
                            batteryLevel = batteryLevel,
                            temperature = temperature,
                            watchName = watchName,
                            timeZoneOption = option,
                            timeOffset = offset,
                            stepCounterData = stepCounterData,
                            stepGoal = stepGoal,
                            weight = weight,
                            distanceKm = distanceKm,
                            calories = calories,
                            isVoiceCommandSupported = isVoiceSupported,
                            isVoiceVerbose = isVoiceVerbose,
                        )
                    }
                }.onFailure {
                    _effects.trySend(UiEffect.ShowSnackbar("Api Error"))
                }
            } finally {
                if (seq == refreshSeq) {
                    _state.update { it.copy(isLoading = false) }
                }
            }
        }
    }

    private fun generateMockStepData(): StepCounterData {
        val hourly = List(144) { index ->
            val hour = index / 6
            if (hour in 7..22) Random.nextInt(20, 350) else 0
        }
        val daily = List(14) { Random.nextInt(4000, 12500) }
        return StepCounterData(
            dayOfWeek = 6,
            month = 8,
            dayOfMonth = 15,
            hourlySteps = hourly,
            dailyHistory = daily,
            currentDaySteps = Random.nextInt(8000, 9500)
        )
    }
}
