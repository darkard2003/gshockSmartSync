import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import org.avmedia.gshockGoogleSync.theme.DigitalClockTextStyle
import java.text.DateFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun RealTimeClock(modifier: Modifier = Modifier, offsetMs: Long = 0L) {
    var timeParts by remember(offsetMs) {
        mutableStateOf(formatTimeParts(getSystemTimeFormat(), offsetMs))
    }

    LaunchedEffect(offsetMs) {
        while (true) {
            val now = System.currentTimeMillis()
            val delayToNextSecond = (1000L - (now % 1000L)).coerceAtLeast(50L)
            delay(delayToNextSecond)
            timeParts = formatTimeParts(getSystemTimeFormat(), offsetMs)
        }
    }

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.Bottom,
    ) {
        Text(
            text = timeParts.first,
            style = DigitalClockTextStyle,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
        )
        if (timeParts.second.isNotEmpty()) {
            Text(
                text = timeParts.second.uppercase(Locale.getDefault()),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 6.dp, bottom = 6.dp),
                maxLines = 1,
            )
        }
    }
}

enum class TimeFormat(val pattern: String) {
    TwelveHour("h:mm:ss a"),
    TwentyFourHour("H:mm:ss")
}

private fun formatTimeParts(format: TimeFormat, offsetMs: Long): Pair<String, String> {
    val date = Date(System.currentTimeMillis() + offsetMs)
    return if (format == TimeFormat.TwelveHour) {
        val time = SimpleDateFormat("h:mm:ss", Locale.getDefault()).format(date)
        val period = SimpleDateFormat("a", Locale.getDefault()).format(date)
        time to period
    } else {
        SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(date) to ""
    }
}

fun getCurrentTime(format: TimeFormat, offsetMs: Long = 0L): String {
    val sdf = SimpleDateFormat(format.pattern, Locale.getDefault())
    return sdf.format(Date(System.currentTimeMillis() + offsetMs))
}

fun getSystemTimeFormat(): TimeFormat {
    val pattern = (DateFormat.getTimeInstance(DateFormat.SHORT) as SimpleDateFormat).toPattern()
    return if (pattern.contains("a")) {
        TimeFormat.TwelveHour
    } else {
        TimeFormat.TwentyFourHour
    }
}
