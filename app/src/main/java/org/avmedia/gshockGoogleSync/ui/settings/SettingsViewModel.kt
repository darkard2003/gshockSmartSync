package org.avmedia.gshockGoogleSync.ui.settings

import android.annotation.SuppressLint
import android.app.NotificationManager
import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.gson.Gson
import com.google.gson.JsonParser
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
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
import org.avmedia.gshockGoogleSync.ui.actions.ActionContainer
import org.avmedia.gshockGoogleSync.ui.common.IWatchFeatureManager
import org.avmedia.gshockGoogleSync.utils.LocalDataStorage
import org.avmedia.gshockapi.model.Settings
import java.text.SimpleDateFormat
import javax.inject.Inject

@Immutable
data class SettingsUiState(
    val locale: SettingsViewModel.Locale = SettingsViewModel.Locale(),
    val operationSound: SettingsViewModel.OperationSound = SettingsViewModel.OperationSound(),
    val light: SettingsViewModel.Light = SettingsViewModel.Light(),
    val powerSavingMode: SettingsViewModel.PowerSavingMode? = null,
    val font: SettingsViewModel.Font? = null,
    val timeAdjustment: SettingsViewModel.TimeAdjustment = SettingsViewModel.TimeAdjustment(),
    val isLoading: Boolean = true,
    val isAutoFilling: Boolean = false,
    val isSending: Boolean = false,
) {
    val isBusy: Boolean
        get() = isLoading || isAutoFilling || isSending
}

sealed interface SettingsIntent {
    data class UpdateLocale(val locale: SettingsViewModel.Locale) : SettingsIntent
    data class UpdateOperationSound(val operationSound: SettingsViewModel.OperationSound) : SettingsIntent
    data class UpdateLight(val light: SettingsViewModel.Light) : SettingsIntent
    data class UpdatePowerSavingMode(val powerSavingMode: SettingsViewModel.PowerSavingMode) : SettingsIntent
    data class UpdateFont(val font: SettingsViewModel.Font) : SettingsIntent
    data class UpdateTimeAdjustment(val timeAdjustment: SettingsViewModel.TimeAdjustment) : SettingsIntent
    data object ApplySmartDefaults : SettingsIntent
    data object SendToWatch : SettingsIntent
}

/**
 * Pure JSON-to-immutable-state parser for watch settings payloads.
 */
internal fun parseSettingsFromJson(
    jsonStr: String,
    current: SettingsUiState,
    supportsPowerSaving: Boolean,
    supportsMultipleFonts: Boolean,
    isAlwaysConnected: Boolean,
): SettingsUiState {
    val jsonObj = JsonParser.parseString(jsonStr).asJsonObject
    var locale = current.locale
    var operationSound = current.operationSound
    var light = current.light
    var powerSavingMode = if (supportsPowerSaving) current.powerSavingMode ?: SettingsViewModel.PowerSavingMode() else null
    var font = if (supportsMultipleFonts) current.font ?: SettingsViewModel.Font() else null
    var timeAdjustment = current.timeAdjustment

    for ((key, element) in jsonObj.entrySet()) {
        if (element.isJsonNull) continue
        val primitive = if (element.isJsonPrimitive) element.asJsonPrimitive else continue

        when (key) {
            "powerSavingMode" -> if (supportsPowerSaving && primitive.isBoolean) {
                powerSavingMode = (powerSavingMode ?: SettingsViewModel.PowerSavingMode())
                    .copy(powerSavingMode = primitive.asBoolean)
            }

            "timeAdjustment" -> if (primitive.isBoolean) {
                timeAdjustment = timeAdjustment.copy(timeAdjustment = primitive.asBoolean)
            }

            "adjustmentTimeMinutes" -> if (!isAlwaysConnected && primitive.isNumber) {
                timeAdjustment = timeAdjustment.copy(adjustmentTimeMinutes = primitive.asInt)
            }

            "buttonTone" -> if (primitive.isBoolean) {
                operationSound = operationSound.copy(sound = primitive.asBoolean)
            }

            "keyVibration" -> if (primitive.isBoolean) {
                operationSound = operationSound.copy(vibrate = primitive.asBoolean)
            }

            "autoLight" -> if (primitive.isBoolean) {
                light = light.copy(autoLight = primitive.asBoolean)
            }

            "lightDuration" -> if (primitive.isString) {
                val duration = if (primitive.asString == SettingsViewModel.Light.LightDuration.TWO_SECONDS.value) {
                    SettingsViewModel.Light.LightDuration.TWO_SECONDS
                } else {
                    SettingsViewModel.Light.LightDuration.FOUR_SECONDS
                }
                light = light.copy(duration = duration)
            }

            "timeFormat" -> if (primitive.isString) {
                val format = if (primitive.asString == SettingsViewModel.Locale.TimeFormat.TWELVE_HOURS.value) {
                    SettingsViewModel.Locale.TimeFormat.TWELVE_HOURS
                } else {
                    SettingsViewModel.Locale.TimeFormat.TWENTY_FOUR_HOURS
                }
                locale = locale.copy(timeFormat = format)
            }

            "dateFormat" -> if (primitive.isString) {
                val format = if (primitive.asString == SettingsViewModel.Locale.DateFormat.MONTH_DAY.value) {
                    SettingsViewModel.Locale.DateFormat.MONTH_DAY
                } else {
                    SettingsViewModel.Locale.DateFormat.DAY_MONTH
                }
                locale = locale.copy(dateFormat = format)
            }

            "language" -> if (primitive.isString) {
                val langName = primitive.asString
                val language = SettingsViewModel.Locale.DayOfWeekLanguage.entries
                    .firstOrNull { it.englishName == langName }
                    ?: locale.dayOfWeekLanguage
                locale = locale.copy(dayOfWeekLanguage = language)
            }

            "font" -> if (supportsMultipleFonts && primitive.isString) {
                val fontType = if (primitive.asString == SettingsViewModel.Font.FontType.CLASSIC.value) {
                    SettingsViewModel.Font.FontType.CLASSIC
                } else {
                    SettingsViewModel.Font.FontType.STANDARD
                }
                font = (font ?: SettingsViewModel.Font()).copy(font = fontType)
            }
        }
    }

    return current.copy(
        locale = locale,
        operationSound = operationSound,
        light = light,
        powerSavingMode = powerSavingMode,
        font = font,
        timeAdjustment = timeAdjustment,
    )
}

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val api: GShockRepository,
    private val watchFeatureManager: IWatchFeatureManager,
    @param:ApplicationContext private val appContext: Context,
    private val actionContainer: ActionContainer,
    private val watchEventBus: WatchEventBus,
) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    private val _effects = Channel<UiEffect>(Channel.BUFFERED)
    val effects: Flow<UiEffect> = _effects.receiveAsFlow()

    private var loadJob: Job? = null
    private var loadSeq: Int = 0
    private var lastSelfSendAtMs: Long = 0L

    init {
        initializeSettings()
        observeEvents()
    }

    fun onIntent(intent: SettingsIntent) {
        when (intent) {
            is SettingsIntent.UpdateLocale -> _uiState.update { it.copy(locale = intent.locale) }
            is SettingsIntent.UpdateOperationSound -> _uiState.update { it.copy(operationSound = intent.operationSound) }
            is SettingsIntent.UpdateLight -> _uiState.update { it.copy(light = intent.light) }
            is SettingsIntent.UpdatePowerSavingMode -> _uiState.update { it.copy(powerSavingMode = intent.powerSavingMode) }
            is SettingsIntent.UpdateFont -> _uiState.update { it.copy(font = intent.font) }
            is SettingsIntent.UpdateTimeAdjustment -> {
                _uiState.update { it.copy(timeAdjustment = intent.timeAdjustment) }
                viewModelScope.launch {
                    saveTimeAdjustment(intent.timeAdjustment)
                }
            }
            SettingsIntent.ApplySmartDefaults -> setSmartDefaults()
            SettingsIntent.SendToWatch -> sendToWatch()
        }
    }

    private fun observeEvents() {
        watchEventBus.observe("DeviceName", "ConnectionSetupComplete", "SettingsUpdated")
            .onEach { event ->
                if (event.name == "SettingsUpdated") {
                    val recentlySent = _uiState.value.isSending ||
                        (System.currentTimeMillis() - lastSelfSendAtMs) < 1_000L
                    if (recentlySent) return@onEach
                }
                initializeSettings()
            }
            .launchIn(viewModelScope)
    }

    private fun initializeSettings() {
        val seq = ++loadSeq
        loadJob?.cancel()

        val supportsPowerSaving = watchFeatureManager.isFeatureSupported("settings.power_saving")
        val supportsMultipleFonts = watchFeatureManager.isFeatureSupported("settings.multiple_fonts")
        val isAlwaysConnected = watchFeatureManager.isFeatureSupported("time_adjustment.always_connected")

        _uiState.update { current ->
            current.copy(
                powerSavingMode = if (supportsPowerSaving) current.powerSavingMode ?: PowerSavingMode() else null,
                font = if (supportsMultipleFonts) current.font ?: Font() else null,
                timeAdjustment = current.timeAdjustment.copy(
                    timeAdjustmentNotifications = LocalDataStorage.getTimeAdjustmentNotification(appContext),
                    fineAdjustment = LocalDataStorage.getFineTimeAdjustment(appContext),
                ),
                isLoading = true,
            )
        }

        loadJob = viewModelScope.launch(Dispatchers.Default) {
            try {
                runCatching {
                    val settingsJson = Gson().toJsonTree(api.getSettings()).asJsonObject
                    val settingStr = Gson().toJson(settingsJson)
                    _uiState.update { current ->
                        parseSettingsFromJson(
                            jsonStr = settingStr,
                            current = current,
                            supportsPowerSaving = supportsPowerSaving,
                            supportsMultipleFonts = supportsMultipleFonts,
                            isAlwaysConnected = isAlwaysConnected,
                        )
                    }
                }.onFailure { e ->
                    if (e !is kotlinx.coroutines.CancellationException) {
                        _effects.trySend(UiEffect.ShowSnackbar(e.message ?: "Error"))
                    }
                }
            } finally {
                if (seq == loadSeq) {
                    _uiState.update { it.copy(isLoading = false) }
                }
            }
        }
    }

    private suspend fun saveTimeAdjustment(timeAdjustment: TimeAdjustment) {
        LocalDataStorage.setTimeAdjustmentNotification(appContext, timeAdjustment.timeAdjustmentNotifications)
        LocalDataStorage.setFineTimeAdjustment(appContext, timeAdjustment.fineAdjustment)
    }

    @Immutable
    data class Locale(
        val timeFormat: TimeFormat = TimeFormat.TWELVE_HOURS,
        val dateFormat: DateFormat = DateFormat.MONTH_DAY,
        val dayOfWeekLanguage: DayOfWeekLanguage = DayOfWeekLanguage.ENGLISH,
    ) {
        enum class TimeFormat(val value: String) {
            TWELVE_HOURS("12h"),
            TWENTY_FOUR_HOURS("24h"),
        }

        enum class DateFormat(val value: String) {
            MONTH_DAY("MM:DD"),
            DAY_MONTH("DD:MM"),
        }

        enum class DayOfWeekLanguage(val nativeName: String, val englishName: String) {
            ENGLISH("English", "English"),
            SPANISH("Español", "Spanish"),
            FRENCH("Français", "French"),
            GERMAN("Deutsch", "German"),
            ITALIAN("Italiano", "Italian"),
            RUSSIAN("Русский", "Russian")
        }
    }

    @Immutable
    data class OperationSound(val sound: Boolean = true, val vibrate: Boolean = false)

    @Immutable
    data class Light(
        val autoLight: Boolean = false,
        val duration: LightDuration = LightDuration.TWO_SECONDS,
    ) {
        enum class LightDuration(val value: String) {
            TWO_SECONDS("2s"),
            FOUR_SECONDS("4s")
        }
    }

    @Immutable
    data class PowerSavingMode(val powerSavingMode: Boolean = false)

    @Immutable
    data class TimeAdjustment(
        val timeAdjustment: Boolean = true,
        val adjustmentTimeMinutes: Int = 0,
        val timeAdjustmentNotifications: Boolean = false,
        val fineAdjustment: Int = 0,
    )

    @Immutable
    data class Font(val font: FontType = FontType.STANDARD) {
        enum class FontType(val value: String) {
            STANDARD("Standard"),
            CLASSIC("Classic")
        }
    }

    @SuppressLint("SimpleDateFormat")
    private suspend fun getSmartDefaults(): SettingsUiState {
        val currentLocale = java.util.Locale.getDefault()

        val language = when (currentLocale.language) {
            "en" -> Locale.DayOfWeekLanguage.ENGLISH
            "es" -> Locale.DayOfWeekLanguage.SPANISH
            "fr" -> Locale.DayOfWeekLanguage.FRENCH
            "de" -> Locale.DayOfWeekLanguage.GERMAN
            "it" -> Locale.DayOfWeekLanguage.ITALIAN
            "ru" -> Locale.DayOfWeekLanguage.RUSSIAN
            else -> Locale.DayOfWeekLanguage.ENGLISH
        }

        val dateTimePattern = SimpleDateFormat().toPattern()
        val parts = dateTimePattern.split(" ")
        val datePattern = parts.getOrElse(0) { "MM/dd/yy" }
        val timePattern = parts.getOrElse(1) { "h:mm" }

        val dateFormat = if (datePattern.lowercase().startsWith("d")) {
            Locale.DateFormat.DAY_MONTH
        } else {
            Locale.DateFormat.MONTH_DAY
        }
        val timeFormat = if (timePattern.firstOrNull() == 'h') {
            Locale.TimeFormat.TWELVE_HOURS
        } else {
            Locale.TimeFormat.TWENTY_FOUR_HOURS
        }

        val notificationManager =
            appContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val buttonTone =
            notificationManager.currentInterruptionFilter == NotificationManager.INTERRUPTION_FILTER_ALL

        val current = _uiState.value
        val powerSavingMode = if (watchFeatureManager.isFeatureSupported("settings.power_saving")) {
            val batteryLevel = api.getBatteryLevel()
            val enablePowerSetting = (batteryLevel <= 15) || (current.powerSavingMode?.powerSavingMode ?: false)
            PowerSavingMode(enablePowerSetting)
        } else {
            null
        }

        val font = if (watchFeatureManager.isFeatureSupported("settings.multiple_fonts")) {
            val currentFontName = api.getSettings().font
            val newFontName = if (currentFontName == "Classic") Font.FontType.CLASSIC else Font.FontType.STANDARD
            Font(newFontName)
        } else {
            null
        }

        val notifyMe = LocalDataStorage.getTimeAdjustmentNotification(appContext)
        return SettingsUiState(
            locale = Locale(timeFormat = timeFormat, dateFormat = dateFormat, dayOfWeekLanguage = language),
            operationSound = OperationSound(sound = buttonTone, vibrate = false),
            light = Light(autoLight = false, duration = Light.LightDuration.TWO_SECONDS),
            powerSavingMode = powerSavingMode,
            font = font,
            timeAdjustment = TimeAdjustment(
                timeAdjustment = true,
                adjustmentTimeMinutes = 30,
                timeAdjustmentNotifications = notifyMe,
                fineAdjustment = 0,
            ),
        )
    }

    private fun setSmartDefaults() {
        if (_uiState.value.isAutoFilling) return
        viewModelScope.launch {
            val startMs = System.currentTimeMillis()
            _uiState.update { it.copy(isAutoFilling = true) }
            try {
                runCatching {
                    val defaults = getSmartDefaults()
                    _uiState.update { current ->
                        defaults.copy(
                            isLoading = current.isLoading,
                            isAutoFilling = current.isAutoFilling,
                            isSending = current.isSending,
                        )
                    }
                    saveTimeAdjustment(defaults.timeAdjustment)
                }.onFailure { e ->
                    _effects.trySend(UiEffect.ShowSnackbar(e.message ?: "Error"))
                }
                ensureMinBusyDuration(startMs, 400L)
            } finally {
                _uiState.update { it.copy(isAutoFilling = false) }
            }
        }
    }

    private fun sendToWatch() {
        if (_uiState.value.isSending) return
        val current = _uiState.value
        val settings = Settings()

        settings.language = current.locale.dayOfWeekLanguage.englishName
        settings.timeFormat = current.locale.timeFormat.value
        settings.dateFormat = current.locale.dateFormat.value

        settings.autoLight = current.light.autoLight
        settings.lightDuration = current.light.duration.value

        if (watchFeatureManager.isFeatureSupported("settings.power_saving")) {
            settings.powerSavingMode = current.powerSavingMode?.powerSavingMode ?: false
        }

        settings.buttonTone = current.operationSound.sound
        settings.keyVibration = current.operationSound.vibrate

        settings.timeAdjustment = current.timeAdjustment.timeAdjustment
        settings.adjustmentTimeMinutes = current.timeAdjustment.adjustmentTimeMinutes

        if (watchFeatureManager.isFeatureSupported("settings.multiple_fonts")) {
            settings.font = current.font?.font?.value ?: Font.FontType.STANDARD.value
        }

        val settingsAction =
            actionContainer.getAction(ActionContainer.SetSettingsAction::class.java)
        if (!settingsAction.shouldRun(ActionContainer.RunEnvironment.DIRECT_INVOCATION)) {
            return
        }

        viewModelScope.launch {
            val startMs = System.currentTimeMillis()
            lastSelfSendAtMs = startMs
            _uiState.update { it.copy(isSending = true) }
            try {
                settingsAction.runWithSettings(appContext, settings)
                ensureMinBusyDuration(startMs, 750L)
            } finally {
                lastSelfSendAtMs = System.currentTimeMillis()
                _uiState.update { it.copy(isSending = false) }
            }
        }
    }
}
