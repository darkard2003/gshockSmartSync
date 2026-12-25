import android.icu.text.MeasureFormat
import android.icu.util.Measure
import android.icu.util.MeasureUnit
import android.telephony.TelephonyManager
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.tooling.preview.Preview
import androidx.core.content.ContextCompat.getSystemService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.avmedia.gshockGoogleSync.theme.GShockTheme
import org.avmedia.gshockGoogleSync.theme.TelemetryValueTextStyle
import java.util.Locale

@Composable
fun WatchTemperature(
    hasTemperature: Boolean,
    isConnected: Boolean,
    isNormalButtonPressed: Boolean,
    temperature: Int,
) {
    WatchTemperatureContent(
        hasTemperature = hasTemperature,
        isConnected = isConnected,
        isNormalButtonPressed = isNormalButtonPressed,
        temperature = temperature
    )
}

@Composable
fun WatchTemperatureContent(
    hasTemperature: Boolean,
    isConnected: Boolean,
    isNormalButtonPressed: Boolean,
    temperature: Int
) {
    val isInspection = LocalInspectionMode.current
    var temperatureText by remember(temperature, isInspection) {
        mutableStateOf(
            if (isInspection && hasTemperature && isConnected && isNormalButtonPressed) {
                "$temperature°C"
            } else {
                ""
            }
        )
    }
    val context = LocalContext.current

    val isHighTemp = temperature >= 40
    val infiniteTransition = rememberInfiniteTransition(label = "temp flash")
    val alpha by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = if (isHighTemp) 0.35f else 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000),
            repeatMode = RepeatMode.Reverse
        ),
        label = "temp alpha"
    )

    LaunchedEffect(temperature) {
        if (isInspection) return@LaunchedEffect
        if (hasTemperature && isConnected && isNormalButtonPressed) {
            launch(Dispatchers.IO) {
                val tm = getSystemService(context, TelephonyManager::class.java)
                val countryCodeValue = tm?.networkCountryIso ?: ""
                val isUS = (countryCodeValue.isNotEmpty() && countryCodeValue.uppercase() == "US")
                val fmt =
                    MeasureFormat.getInstance(Locale.getDefault(), MeasureFormat.FormatWidth.SHORT)
                val measure = if (isUS) {
                    Measure(((temperature * 9 / 5) + 32), MeasureUnit.FAHRENHEIT)
                } else {
                    Measure(temperature, MeasureUnit.CELSIUS)
                }

                launch(Dispatchers.Main) {
                    temperatureText = fmt.format(measure)
                }
            }
        } else if (!hasTemperature) {
            temperatureText = ""
        }
    }

    Text(
        text = temperatureText.ifBlank { "—" },
        style = TelemetryValueTextStyle,
        color = if (isHighTemp) GShockTheme.semanticColors.thermalAlert else MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        modifier = Modifier.alpha(if (isHighTemp) alpha else 1f),
    )
}

@Preview(showBackground = true)
@Composable
fun PreviewWatchTemperatureNormal() {
    org.avmedia.gshockGoogleSync.ui.common.PreviewContainer {
        WatchTemperatureContent(
            hasTemperature = true,
            isConnected = true,
            isNormalButtonPressed = true,
            temperature = 25
        )
    }
}
