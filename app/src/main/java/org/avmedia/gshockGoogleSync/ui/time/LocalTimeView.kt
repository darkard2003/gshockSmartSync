package org.avmedia.gshockGoogleSync.ui.time

import RealTimeClock
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import org.avmedia.gshockGoogleSync.R
import org.avmedia.gshockGoogleSync.scratchpad.TimeSettingsStorage
import org.avmedia.gshockGoogleSync.ui.common.AppButton
import org.avmedia.gshockGoogleSync.ui.common.AppButtonStyle
import org.avmedia.gshockGoogleSync.ui.common.AppCard
import org.avmedia.gshockGoogleSync.ui.common.InfoButton
import java.util.TimeZone

@Composable
fun LocalTimeView(
    timeOffset: Long,
    timeZoneOption: TimeSettingsStorage.TimeZoneOption,
    onSetTimeZoneOption: (TimeSettingsStorage.TimeZoneOption) -> Unit,
    onSendTimeToWatch: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isSending: Boolean = false,
) {
    AppCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(id = R.string.local_time).uppercase(),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                letterSpacing = 0.8.sp,
            )

            RealTimeClock(offsetMs = timeOffset)

            TimeZoneTextView(
                timeZoneOption = timeZoneOption,
                onSetTimeZoneOption = onSetTimeZoneOption,
                textSize = 14.sp,
            )

            AppButton(
                text = stringResource(id = R.string.send_to_watch),
                onClick = onSendTimeToWatch,
                enabled = enabled,
                isLoading = isSending,
                style = AppButtonStyle.Primary,
                icon = Icons.Rounded.Sync,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
fun TextClockComposable(
    modifier: Modifier = Modifier,
    timeOffset: Long = 0L
) {
    RealTimeClock(modifier = modifier, offsetMs = timeOffset)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimeZoneTextView(
    timeZoneOption: TimeSettingsStorage.TimeZoneOption,
    onSetTimeZoneOption: (TimeSettingsStorage.TimeZoneOption) -> Unit,
    modifier: Modifier = Modifier,
    textSize: TextUnit,
) {
    var systemTimeZoneId by remember { mutableStateOf(TimeZone.getDefault().id) }
    var expanded by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        while (true) {
            systemTimeZoneId = TimeZone.getDefault().id
            kotlinx.coroutines.delay(1000L)
        }
    }

    val displayValue = when (timeZoneOption) {
        TimeSettingsStorage.TimeZoneOption.SYSTEM -> systemTimeZoneId
        TimeSettingsStorage.TimeZoneOption.LOCAL_MEAN_TIME -> stringResource(R.string.local_mean_time)
        TimeSettingsStorage.TimeZoneOption.LOCAL_SOLAR_TIME -> stringResource(R.string.local_solar_time)
        TimeSettingsStorage.TimeZoneOption.SIDEREAL_TIME -> stringResource(R.string.sidereal_time)
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.fillMaxWidth(),
    ) {
        ExposedDropdownMenuBox(
            expanded = expanded,
            onExpandedChange = { expanded = !expanded },
            modifier = Modifier
                .weight(1f, fill = false)
                .zIndex(1f)
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                modifier = Modifier.menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, true),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .padding(start = 12.dp, end = 6.dp, top = 7.dp, bottom = 7.dp),
                ) {
                    Text(
                        text = displayValue,
                        style = MaterialTheme.typography.labelLarge,
                        fontSize = textSize,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded)
                }
            }

            ExposedDropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false }
            ) {
                DropdownMenuItem(
                    text = { Text(systemTimeZoneId) },
                    onClick = {
                        onSetTimeZoneOption(TimeSettingsStorage.TimeZoneOption.SYSTEM)
                        expanded = false
                    }
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.local_mean_time)) },
                    onClick = {
                        onSetTimeZoneOption(TimeSettingsStorage.TimeZoneOption.LOCAL_MEAN_TIME)
                        expanded = false
                    }
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.local_solar_time)) },
                    onClick = {
                        onSetTimeZoneOption(TimeSettingsStorage.TimeZoneOption.LOCAL_SOLAR_TIME)
                        expanded = false
                    }
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.sidereal_time)) },
                    onClick = {
                        onSetTimeZoneOption(TimeSettingsStorage.TimeZoneOption.SIDEREAL_TIME)
                        expanded = false
                    }
                )
            }
        }
        Spacer(modifier = Modifier.width(6.dp))
        InfoButton(
            infoText = stringResource(id = R.string.time_zone_info),
            iconSize = 18.dp,
        )
    }
}

@Preview(showBackground = true)
@Composable
fun PreviewLocalTimeCard() {
    org.avmedia.gshockGoogleSync.ui.common.PreviewContainer {
        LocalTimeView(
            timeOffset = 0L,
            timeZoneOption = TimeSettingsStorage.TimeZoneOption.SYSTEM,
            onSetTimeZoneOption = {},
            onSendTimeToWatch = {},
        )
    }
}
