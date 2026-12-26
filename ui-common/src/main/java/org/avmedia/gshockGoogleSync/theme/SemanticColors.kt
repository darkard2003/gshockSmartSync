package org.avmedia.gshockGoogleSync.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class GShockSemanticColors(
    val batteryGood: Color,
    val batteryWarn: Color,
    val batteryLow: Color,
    val thermalAlert: Color,
    val connectedDot: Color,
    val telemetryChipContainer: Color,
)

val LightSemanticColors = GShockSemanticColors(
    batteryGood = Color(0xFF1B8A5A),
    batteryWarn = Color(0xFFB45309),
    batteryLow = Color(0xFFB91C1C),
    thermalAlert = Color(0xFFB91C1C),
    connectedDot = Color(0xFF15803D),
    telemetryChipContainer = Color(0xFFEAEFF6),
)

val DarkSemanticColors = GShockSemanticColors(
    batteryGood = Color(0xFF4ADE80),
    batteryWarn = Color(0xFFFBBF24),
    batteryLow = Color(0xFFF87171),
    thermalAlert = Color(0xFFF87171),
    connectedDot = Color(0xFF4ADE80),
    telemetryChipContainer = Color(0xFF11151B),
)

val LocalGShockSemanticColors = staticCompositionLocalOf { DarkSemanticColors }
