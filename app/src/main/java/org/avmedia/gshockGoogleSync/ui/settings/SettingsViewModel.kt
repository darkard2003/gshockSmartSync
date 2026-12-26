package org.avmedia.gshockGoogleSync.ui.settings

import android.annotation.SuppressLint
import android.app.NotificationManager
import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.gson.Gson
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import java.text.SimpleDateFormat
import java.util.concurrent.atomic.AtomicLong
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.avmedia.gshockGoogleSync.core.ui.ensureMinBusyDuration
import org.avmedia.gshockGoogleSync.core.ui.monotonicNowMs
import org.avmedia.gshockGoogleSync.di.GShockRepository
import org.avmedia.gshockGoogleSync.ActionContainer
import org.avmedia.gshockGoogleSync.session.ChangeTracker
import org.avmedia.gshockGoogleSync.session.ComponentId
import org.avmedia.gshockGoogleSync.session.SessionManager
import org.avmedia.gshockGoogleSync.utils.LocalDataStorage
import org.avmedia.gshockapi.model.Settings
import org.json.JSONObject
import org.avmedia.gshockGoogleSync.ui.common.AppSnackbar
import org.avmedia.gshockGoogleSync.ui.common.IWatchFeatureManager
import org.avmedia.gshockapi.EventAction
import org.avmedia.gshockapi.ProgressEvents
import timber.log.Timber

abstract class Setting(val name: String) {
    open suspend fun save() {} // Default empty implementation
}

data class SettingsState(
    val settings: List<Setting> = emptyList(),
    val settingsMap: Map<Class<out Setting>, Setting> = emptyMap(),
)

@HiltViewModel
class SettingsViewModel
@Inject
constructor(
    private val api: GShockRepository,
    private val watchFeatureManager: IWatchFeatureManager,
    @param:ApplicationContext private val appContext: Context,
    private val actionContainer: ActionContainer,
    private val sessionManager: SessionManager,
) : ViewModel() {

    // Compares what would be sent with what was last read from, or sent to, the watch.
    private val changes = ChangeTracker<String>(ComponentId.SETTINGS, sessionManager)

    /** True while the settings differ from what is on the watch. */
    val isModified: StateFlow<Boolean> = sessionManager.isPendingSaveFlow(ComponentId.SETTINGS)
        .stateIn(viewModelScope, SharingStarted.Eagerly, sessionManager.isPendingSave(ComponentId.SETTINGS))

    fun onSettingUpdated(setting: Setting) {
        updateSetting(setting)
        changes.update(snapshot())
    }

    private val _state = MutableStateFlow(SettingsState())
    val state: StateFlow<SettingsState> = _state.asStateFlow()

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _isAutoFilling = MutableStateFlow(false)
    val isAutoFilling: StateFlow<Boolean> = _isAutoFilling.asStateFlow()

    private val _isSending = MutableStateFlow(false)
    val isSending: StateFlow<Boolean> = _isSending.asStateFlow()

    private var loadJob: Job? = null
    private val loadSeq = AtomicLong(0L)

    init {
        initializeSettings()
        setupEventSubscription()
        reloadOnSetupComplete()
    }

    /** Reloads when a connection finishes setup after this ViewModel was created. */
    private fun reloadOnSetupComplete() {
        viewModelScope.launch {
            sessionManager.sessionState
                .map { it.isSetupComplete }
                .distinctUntilChanged()
                .drop(1)
                .filter { it }
                .collect { initializeSettings(reason = "setup complete") }
        }
    }

    private var eventSubscription: AutoCloseable? = null

    override fun onCleared() {
        eventSubscription?.close()
    }

    private fun setupEventSubscription() {
        eventSubscription = ProgressEvents.subscribe(
            arrayOf(
                EventAction("SettingsUpdated") {
                    val payload = ProgressEvents.getPayload("SettingsUpdated") as? Settings
                    if (payload != null) {
                        applyFreshSettings(payload, reason = "SettingsUpdated event")
                    } else if (!_isSending.value) {
                        initializeSettings(reason = "SettingsUpdated event")
                    }
                }
            ))
    }

    private fun seedMissingDefaults() {
        val currentMap = _state.value.settingsMap
        val defaults = filter(
            arrayListOf(
                currentMap[Locale::class.java] ?: Locale(),
                currentMap[OperationSound::class.java] ?: OperationSound(),
                currentMap[Light::class.java] ?: Light(),
                currentMap[PowerSavingMode::class.java] ?: PowerSavingMode(),
                currentMap[Font::class.java] ?: Font(),
                currentMap[TimeAdjustment::class.java] ?: TimeAdjustment(appContext),
            )
        )
        updateSettingsAndMap(defaults)
    }

    private fun applyFreshSettings(freshSettings: Settings, reason: String) {
        Timber.i("Applying fresh settings quietly, reason=%s", reason)
        val seq = loadSeq.incrementAndGet()
        viewModelScope.launch(Dispatchers.Main.immediate) {
            loadJob?.cancel()
            loadJob = viewModelScope.launch(Dispatchers.Default) {
                val settingsJson = Gson().toJsonTree(freshSettings).asJsonObject
                val settingStr = Gson().toJson(settingsJson)
                val parsed = fromJson(settingStr)
                if (seq == loadSeq.get()) {
                    updateSettingsAndMap(parsed)
                    snapshot().let { changes.setBaseline(it, it) }
                }
            }
        }
    }

    private fun initializeSettings(freshSettings: Settings? = null, reason: String = "init") {
        Timber.i("Settings re-read from watch, reason=%s, fromPayload=%s", reason, freshSettings != null)
        // Preserve existing UI values while refreshing from the watch so nothing flashes back to defaults.
        seedMissingDefaults()

        val seq = loadSeq.incrementAndGet()
        viewModelScope.launch(Dispatchers.Main.immediate) {
            loadJob?.cancel()
            _isLoading.value = true

            loadJob = viewModelScope.launch(Dispatchers.Default) {
                try {
                    val settings = freshSettings ?: runCatching { api.getSettings() }
                        .onFailure { Timber.w(it, "Failed to read settings from watch") }
                        .getOrNull() ?: return@launch
                    Timber.i("Settings from watch: autoLight=%s, lightDuration=%s", settings.autoLight, settings.lightDuration)
                    val settingsJson = Gson().toJsonTree(settings).asJsonObject
                    val settingStr = Gson().toJson(settingsJson)
                    val parsed = fromJson(settingStr)
                    if (seq == loadSeq.get()) {
                        updateSettingsAndMap(parsed)
                        // The values were just re-read from the watch: this is the new baseline.
                        snapshot().let { changes.setBaseline(it, it) }
                    }
                } finally {
                    if (seq == loadSeq.get()) {
                        _isLoading.value = false
                    }
                }
            }
        }
    }

    private fun updateSettingsAndMap(newSettings: ArrayList<Setting>) {
        val newMap = newSettings.associateBy { it::class.java }
        _state.update { it.copy(settings = newSettings, settingsMap = newMap) }
    }

    @Suppress("UNCHECKED_CAST")
    fun <T : Setting> getSetting(type: Class<T>): T {
        return state.value.settingsMap[type] as T
    }

    private fun updateSetting(updatedSetting: Setting) {
        val currentList = state.value.settings.toMutableList()
        val index = currentList.indexOfFirst { it::class == updatedSetting::class }
        if (index != -1) {
            currentList[index] = updatedSetting
            val newMap = state.value.settingsMap.toMutableMap()
            newMap[updatedSetting::class.java] = updatedSetting
            _state.update { it.copy(settings = currentList, settingsMap = newMap) }
            viewModelScope.launch { updatedSetting.save() }
        }
    }

    data class Locale(
        var timeFormat: TimeFormat = TimeFormat.TWELVE_HOURS,
        var dateFormat: DateFormat = DateFormat.MONTH_DAY,
        var dayOfWeekLanguage: DayOfWeekLanguage = DayOfWeekLanguage.ENGLISH,
    ) : Setting("Locale") {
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

    data class OperationSound(var sound: Boolean = true, var vibrate: Boolean = false) :
        Setting("Button Sound")

    data class Light(
        var autoLight: Boolean = false,
        var duration: LightDuration = LightDuration.TWO_SECONDS,
    ) : Setting("Light") {
        enum class LightDuration(val value: String) {
            TWO_SECONDS("2s"),
            FOUR_SECONDS("4s")
        }
    }

    data class PowerSavingMode(var powerSavingMode: Boolean = false) : Setting("Power Saving Mode")

    data class TimeAdjustment(
        val appContext: Context,
        var timeAdjustment: Boolean = true,
        var adjustmentTimeMinutes: Int = 0,
        var timeAdjustmentNotifications: Boolean =
            LocalDataStorage.getTimeAdjustmentNotification(appContext),
        var fineAdjustment: Int = LocalDataStorage.getFineTimeAdjustment(appContext),
    ) : Setting("Time Adjustment") {
        override suspend fun save() {
            LocalDataStorage.setTimeAdjustmentNotification(appContext, timeAdjustmentNotifications)
            LocalDataStorage.setFineTimeAdjustment(appContext, fineAdjustment)
        }
    }

    data class Font(var font: FontType = FontType.STANDARD) : Setting("Font") {
        enum class FontType(val value: String) {
            STANDARD("Standard"),
            CLASSIC("Classic")
        }
    }

    private fun filter(settings: ArrayList<Setting>): ArrayList<Setting> {
        return settings.filter { setting ->
            when (setting) {
                is PowerSavingMode -> watchFeatureManager.isFeatureSupported("settings.power_saving")
                is Font -> watchFeatureManager.isFeatureSupported("settings.multiple_fonts")
                else -> true
            }
        } as
                ArrayList<Setting>
    }

    @Synchronized
    fun fromJson(jsonStr: String): ArrayList<Setting> {
        val currentMap = state.value.settingsMap
        var locale = (currentMap[Locale::class.java] as? Locale)?.copy() ?: Locale()
        var opSound = (currentMap[OperationSound::class.java] as? OperationSound)?.copy() ?: OperationSound()
        var light = (currentMap[Light::class.java] as? Light)?.copy() ?: Light()
        var powerSaving = (currentMap[PowerSavingMode::class.java] as? PowerSavingMode)?.copy() ?: PowerSavingMode()
        var font = (currentMap[Font::class.java] as? Font)?.copy() ?: Font()
        var timeAdjustment = (currentMap[TimeAdjustment::class.java] as? TimeAdjustment)?.copy() ?: TimeAdjustment(appContext)

        val jsonObj = JSONObject(jsonStr)
        val jsonObjKeys = jsonObj.keys()

        while (jsonObjKeys.hasNext()) {
            val key: String = jsonObjKeys.next()
            val value = jsonObj[key]

            when (key) {
                "powerSavingMode" -> if (watchFeatureManager.isFeatureSupported("settings.power_saving")) {
                    powerSaving = powerSaving.copy(powerSavingMode = value == true)
                }
                "timeAdjustment" -> timeAdjustment = timeAdjustment.copy(timeAdjustment = value == true)
                "adjustmentTimeMinutes" -> if (!watchFeatureManager.isFeatureSupported("time_adjustment.always_connected")) {
                    (value as? Number)?.let {
                        timeAdjustment = timeAdjustment.copy(adjustmentTimeMinutes = it.toInt())
                    }
                }
                "buttonTone" -> opSound = opSound.copy(sound = value == true)
                "keyVibration" -> opSound = opSound.copy(vibrate = value == true)
                "autoLight" -> light = light.copy(autoLight = value == true)
                "lightDuration" -> light = light.copy(
                    duration = if (value == Light.LightDuration.TWO_SECONDS.value) {
                        Light.LightDuration.TWO_SECONDS
                    } else {
                        Light.LightDuration.FOUR_SECONDS
                    }
                )
                "timeFormat" -> locale = locale.copy(
                    timeFormat = if (value == Locale.TimeFormat.TWELVE_HOURS.value) {
                        Locale.TimeFormat.TWELVE_HOURS
                    } else {
                        Locale.TimeFormat.TWENTY_FOUR_HOURS
                    }
                )
                "dateFormat" -> locale = locale.copy(
                    dateFormat = if (value == Locale.DateFormat.MONTH_DAY.value) {
                        Locale.DateFormat.MONTH_DAY
                    } else {
                        Locale.DateFormat.DAY_MONTH
                    }
                )
                "language" -> {
                    val lang = when (value) {
                        Locale.DayOfWeekLanguage.ENGLISH.englishName -> Locale.DayOfWeekLanguage.ENGLISH
                        Locale.DayOfWeekLanguage.SPANISH.englishName -> Locale.DayOfWeekLanguage.SPANISH
                        Locale.DayOfWeekLanguage.FRENCH.englishName -> Locale.DayOfWeekLanguage.FRENCH
                        Locale.DayOfWeekLanguage.GERMAN.englishName -> Locale.DayOfWeekLanguage.GERMAN
                        Locale.DayOfWeekLanguage.ITALIAN.englishName -> Locale.DayOfWeekLanguage.ITALIAN
                        Locale.DayOfWeekLanguage.RUSSIAN.englishName -> Locale.DayOfWeekLanguage.RUSSIAN
                        else -> locale.dayOfWeekLanguage
                    }
                    locale = locale.copy(dayOfWeekLanguage = lang)
                }
                "font" -> if (watchFeatureManager.isFeatureSupported("settings.multiple_fonts")) {
                    font = font.copy(
                        font = if (value == Font.FontType.CLASSIC.value) {
                            Font.FontType.CLASSIC
                        } else {
                            Font.FontType.STANDARD
                        }
                    )
                }
            }
        }

        return filter(
            arrayListOf(
                locale,
                opSound,
                light,
                powerSaving,
                font,
                timeAdjustment,
            )
        )
    }

    @SuppressLint("SimpleDateFormat")
    private suspend fun getSmartDefaults(): ArrayList<Setting> {
        val smartSettings = arrayListOf<Setting>()
        val currentLocale = java.util.Locale.getDefault()

        val language =
            when (currentLocale.language) {
                "en" -> Locale.DayOfWeekLanguage.ENGLISH
                "es" -> Locale.DayOfWeekLanguage.SPANISH
                "fr" -> Locale.DayOfWeekLanguage.FRENCH
                "de" -> Locale.DayOfWeekLanguage.GERMAN
                "it" -> Locale.DayOfWeekLanguage.ITALIAN
                "ru" -> Locale.DayOfWeekLanguage.RUSSIAN
                else -> Locale.DayOfWeekLanguage.ENGLISH
            }

        val dateTimePattern = SimpleDateFormat().toPattern()
        val datePattern = dateTimePattern.split(" ")[0]
        val timePattern = dateTimePattern.split(" ")[1]

        val dateFormat =
            if (datePattern.lowercase().startsWith("d")) {
                Locale.DateFormat.DAY_MONTH
            } else {
                Locale.DateFormat.MONTH_DAY
            }
        val timeFormat =
            if (timePattern[0] == 'h') {
                Locale.TimeFormat.TWELVE_HOURS
            } else {
                Locale.TimeFormat.TWENTY_FOUR_HOURS
            }
        val locale =
            Locale(
                timeFormat = timeFormat,
                dateFormat = dateFormat,
                dayOfWeekLanguage = language
            )
        smartSettings.add(locale)

        val notificationManager =
            appContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val buttonTone =
            notificationManager.currentInterruptionFilter ==
                    NotificationManager.INTERRUPTION_FILTER_ALL
        val operationSound = OperationSound(buttonTone)
        smartSettings.add(operationSound)

        val autoLight = false
        val light = Light(autoLight, Light.LightDuration.TWO_SECONDS)
        smartSettings.add(light)

        if (watchFeatureManager.isFeatureSupported("settings.power_saving")) {
            val batteryLevel = api.getBatteryLevel()
            val currentPowerSavingMode: PowerSavingMode =
                state.value.settingsMap[PowerSavingMode::class.java] as PowerSavingMode

            val enablePowerSetting = (batteryLevel <= 15) || currentPowerSavingMode.powerSavingMode
            val powerSavings = PowerSavingMode(enablePowerSetting)
            smartSettings.add(powerSavings)
        }
        if (watchFeatureManager.isFeatureSupported("settings.multiple_fonts")) {
            val currentFontName = api.getSettings().font
            val newFontName = if (currentFontName == "Classic") Font.FontType.CLASSIC else Font.FontType.STANDARD
            val font = Font(newFontName)
            smartSettings.add(font)
        }

        val notifyMe = LocalDataStorage.getTimeAdjustmentNotification(appContext)
        val timeAdjustment =
            TimeAdjustment(
                appContext = appContext,
                timeAdjustment = true,
                adjustmentTimeMinutes = 30,
                timeAdjustmentNotifications = notifyMe,
                fineAdjustment = 0
            )
        smartSettings.add(timeAdjustment)

        return smartSettings
    }

    fun setSmartDefaults() {
        if (_isAutoFilling.value || _isSending.value) return
        val startMs = monotonicNowMs()
        _isAutoFilling.value = true
        viewModelScope.launch {
            try {
                runCatching {
                    updateSettingsAndMap(getSmartDefaults())
                    state.value.settings.forEach { it.save() }
                    changes.update(snapshot())
                }
                    .onFailure { e -> AppSnackbar(e.message ?: "Error") }
            } finally {
                ensureMinBusyDuration(startMs, 400L)
                _isAutoFilling.value = false
            }
        }
    }

    /** The values the watch would get if the user tapped Send now. */
    private fun buildSettings(): Settings {
        val settings = Settings()

        val localeSetting: Locale = state.value.settingsMap[Locale::class.java] as Locale
        settings.language = localeSetting.dayOfWeekLanguage.englishName
        settings.timeFormat = localeSetting.timeFormat.value
        settings.dateFormat = localeSetting.dateFormat.value

        val lightSetting: Light = state.value.settingsMap[Light::class.java] as Light
        settings.autoLight = lightSetting.autoLight
        settings.lightDuration = lightSetting.duration.value

        if (watchFeatureManager.isFeatureSupported("settings.power_saving")) {
            val powerSavingMode: PowerSavingMode =
                state.value.settingsMap[PowerSavingMode::class.java] as PowerSavingMode
            settings.powerSavingMode = powerSavingMode.powerSavingMode
        }

        val buttonTone: OperationSound =
            state.value.settingsMap[OperationSound::class.java] as OperationSound
        settings.buttonTone = buttonTone.sound
        settings.keyVibration = buttonTone.vibrate

        val timeAdjustment: TimeAdjustment =
            state.value.settingsMap[TimeAdjustment::class.java] as TimeAdjustment
        settings.timeAdjustment = timeAdjustment.timeAdjustment
        settings.adjustmentTimeMinutes = timeAdjustment.adjustmentTimeMinutes

        if (watchFeatureManager.isFeatureSupported("settings.multiple_fonts")) {
            val fontSetting: Font = state.value.settingsMap[Font::class.java] as Font
            settings.font = fontSetting.font.value
        }

        return settings
    }

    private fun snapshot(settings: Settings = buildSettings()): String = Gson().toJson(settings)

    fun sendToWatch() {
        if (_isSending.value || _isAutoFilling.value) return
        val settings = buildSettings()

        val settingsAction =
            actionContainer.getAction(ActionContainer.SetSettingsAction::class.java)
        if (!settingsAction.shouldRun(ActionContainer.RunEnvironment.DIRECT_INVOCATION)) {
            return
        }

        // Disable the Send button right away; it is re-enabled below only if the send fails.
        val sent = snapshot(settings)
        val previousBaseline = changes.baseline()
        changes.setBaseline(sent, sent)
        val startMs = monotonicNowMs()
        _isSending.value = true
        viewModelScope.launch {
            try {
                val saved = settingsAction.runWithSettings(appContext, settings)
                if (!saved) {
                    changes.setBaseline(previousBaseline, snapshot())
                }
            } finally {
                ensureMinBusyDuration(startMs, 750L)
                _isSending.value = false
            }
        }
    }
}