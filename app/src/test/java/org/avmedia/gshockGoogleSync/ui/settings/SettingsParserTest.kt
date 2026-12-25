package org.avmedia.gshockGoogleSync.ui.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsParserTest {

    @Test
    fun parseSettingsFromJson_producesImmutableUpdatedState() {
        val initial = SettingsUiState(
            powerSavingMode = SettingsViewModel.PowerSavingMode(false),
            font = SettingsViewModel.Font(SettingsViewModel.Font.FontType.STANDARD),
            timeAdjustment = SettingsViewModel.TimeAdjustment(
                timeAdjustment = false,
                adjustmentTimeMinutes = 5,
                timeAdjustmentNotifications = true,
                fineAdjustment = 10,
            ),
        )

        val json = """
            {
              "powerSavingMode": true,
              "timeAdjustment": true,
              "adjustmentTimeMinutes": 30,
              "buttonTone": false,
              "keyVibration": true,
              "autoLight": true,
              "lightDuration": "4s",
              "timeFormat": "24h",
              "dateFormat": "DD:MM",
              "language": "Spanish",
              "font": "Classic"
            }
        """.trimIndent()

        val updated = parseSettingsFromJson(
            jsonStr = json,
            current = initial,
            supportsPowerSaving = true,
            supportsMultipleFonts = true,
            isAlwaysConnected = false,
        )

        // Original instance remains untouched (immutability)
        assertEquals(false, initial.powerSavingMode?.powerSavingMode)
        assertEquals(SettingsViewModel.Locale.TimeFormat.TWELVE_HOURS, initial.locale.timeFormat)

        assertEquals(true, updated.powerSavingMode?.powerSavingMode)
        assertEquals(true, updated.timeAdjustment.timeAdjustment)
        assertEquals(30, updated.timeAdjustment.adjustmentTimeMinutes)
        assertTrue(updated.timeAdjustment.timeAdjustmentNotifications)
        assertEquals(10, updated.timeAdjustment.fineAdjustment)
        assertEquals(false, updated.operationSound.sound)
        assertEquals(true, updated.operationSound.vibrate)
        assertEquals(true, updated.light.autoLight)
        assertEquals(SettingsViewModel.Light.LightDuration.FOUR_SECONDS, updated.light.duration)
        assertEquals(SettingsViewModel.Locale.TimeFormat.TWENTY_FOUR_HOURS, updated.locale.timeFormat)
        assertEquals(SettingsViewModel.Locale.DateFormat.DAY_MONTH, updated.locale.dateFormat)
        assertEquals(SettingsViewModel.Locale.DayOfWeekLanguage.SPANISH, updated.locale.dayOfWeekLanguage)
        assertEquals(SettingsViewModel.Font.FontType.CLASSIC, updated.font?.font)
    }

    @Test
    fun parseSettingsFromJson_respectsFeatureFlags() {
        val json = """
            {
              "powerSavingMode": true,
              "font": "Classic",
              "adjustmentTimeMinutes": 45
            }
        """.trimIndent()

        val updated = parseSettingsFromJson(
            jsonStr = json,
            current = SettingsUiState(
                timeAdjustment = SettingsViewModel.TimeAdjustment(adjustmentTimeMinutes = 0)
            ),
            supportsPowerSaving = false,
            supportsMultipleFonts = false,
            isAlwaysConnected = true,
        )

        assertNull(updated.powerSavingMode)
        assertNull(updated.font)
        assertEquals(0, updated.timeAdjustment.adjustmentTimeMinutes)
    }
}
