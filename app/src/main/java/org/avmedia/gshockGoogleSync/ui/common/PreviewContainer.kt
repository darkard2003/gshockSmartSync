package org.avmedia.gshockGoogleSync.ui.common

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import org.avmedia.gshockGoogleSync.theme.GShockSmartSyncTheme

class PreviewWatchFeatureManager(
    private val watchName: String = "CASIO GA-B2100",
    private val supportedFeatures: Set<String> = DEFAULT_FEATURES,
    private val supportedCards: Set<String> = DEFAULT_CARDS,
    private val stringValues: Map<String, String> = DEFAULT_STRINGS,
    private val alarmCount: Int = 5,
) : IWatchFeatureManager {
    override fun isFeatureSupported(featureId: String): Boolean = featureId in supportedFeatures
    override fun isCardSupported(cardId: String): Boolean = cardId in supportedCards
    override fun getString(featureId: String): String? = stringValues[featureId]
    override fun getWatchName(): String = watchName
    override fun getAlarmCount(): Int = alarmCount

    companion object {
        val DEFAULT_FEATURES = setOf(
            "locale_card",
            "operation_tone_card",
            "light_card",
            "power_saving_card",
            "time_adjustment_card",
            "home_time_card",
            "battery_temperature_card",
            "locale.date_format",
            "locale.time_format",
            "locale.week_language",
            "settings.power_saving",
            "settings.watch_settings",
            "light.auto_light",
            "light.duration",
            "operation_tone.sound",
            "time.battery",
            "time.world_cities",
            "time.home_time",
            "time.temperature",
            "time.timer",
            "actions.reminders",
            "actions.configurable",
            "alarms",
            "time_adjustment.minutes",
        )
        val DEFAULT_CARDS = setOf(
            "locale_card",
            "operation_tone_card",
            "light_card",
            "power_saving_card",
            "time_adjustment_card",
            "home_time_card",
            "battery_temperature_card",
        )
        val DEFAULT_STRINGS = mapOf(
            "light.short_duration" to "1.5s",
            "light.long_duration" to "3s",
        )
    }
}

@Composable
fun PreviewContainer(
    featureManager: IWatchFeatureManager = PreviewWatchFeatureManager(),
    content: @Composable () -> Unit,
) {
    GShockSmartSyncTheme(
        darkTheme = isSystemInDarkTheme(),
        dynamicColor = false,
    ) {
        CompositionLocalProvider(LocalWatchFeatureManager provides featureManager) {
            Surface(
                color = MaterialTheme.colorScheme.background,
                content = content,
            )
        }
    }
}
