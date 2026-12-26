package org.avmedia.gshockGoogleSync.ui.time

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import org.avmedia.gshockGoogleSync.R
import org.avmedia.gshockGoogleSync.theme.GShockTheme
import org.avmedia.gshockGoogleSync.theme.TelemetryValueTextStyle
import org.avmedia.gshockGoogleSync.ui.common.LocalWatchFeatureManager

@Composable
fun Battery(
    batteryLevel: Int,
    modifier: Modifier = Modifier,
) {
    val watchFeatureManager = LocalWatchFeatureManager.current
    if (!watchFeatureManager.isFeatureSupported("time.battery")) return
    BatteryIcon(level = batteryLevel, modifier = modifier)
}

/** The battery icon filled to [level] percent, with the percent beside it. */
@Composable
fun BatteryIcon(
    level: Int,
    modifier: Modifier = Modifier,
) {
    val clamped = level.coerceIn(0, 100)
    val description = stringResource(R.string.battery_level)
    val fraction by animateFloatAsState(
        targetValue = clamped / 100f,
        animationSpec = tween(durationMillis = 450),
        label = "batteryFill",
    )

    val semantic = GShockTheme.semanticColors
    val fillColor = when {
        clamped >= 50 -> semantic.batteryGood
        clamped >= 20 -> semantic.batteryWarn
        else -> semantic.batteryLow
    }
    val outlineColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Canvas(
            modifier = Modifier
                .size(width = 30.dp, height = 16.dp)
                .semantics {
                    contentDescription = description
                    stateDescription = "$clamped%"
                    role = Role.Image
                },
        ) {
            val stroke = 1.6.dp.toPx()
            val capWidth = 2.6.dp.toPx()
            val bodyWidth = size.width - capWidth - stroke - 1.dp.toPx()
            val bodyHeight = size.height - stroke
            val bodyTop = stroke / 2f

            // Battery outline
            drawRoundRect(
                color = outlineColor,
                topLeft = Offset(stroke / 2f, bodyTop),
                size = Size(bodyWidth, bodyHeight),
                cornerRadius = CornerRadius(3.5.dp.toPx(), 3.5.dp.toPx()),
                style = Stroke(width = stroke),
            )

            // Positive terminal cap
            val capHeight = bodyHeight * 0.45f
            drawRoundRect(
                color = outlineColor,
                topLeft = Offset(bodyWidth + stroke + 1.dp.toPx(), (size.height - capHeight) / 2f),
                size = Size(capWidth, capHeight),
                cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx()),
            )

            // Animated fill bar
            val inset = stroke + 1.4.dp.toPx()
            val maxFillWidth = (bodyWidth - stroke - 2.8.dp.toPx()).coerceAtLeast(0f)
            val fillWidth = (maxFillWidth * fraction).coerceAtLeast(if (clamped > 0) 2.dp.toPx() else 0f)
            if (fillWidth > 0f) {
                drawRoundRect(
                    color = fillColor,
                    topLeft = Offset(inset, bodyTop + 1.6.dp.toPx()),
                    size = Size(fillWidth, (bodyHeight - 3.2.dp.toPx()).coerceAtLeast(0f)),
                    cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
                )
            }
        }

        Text(
            text = "$clamped%",
            style = TelemetryValueTextStyle,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}
