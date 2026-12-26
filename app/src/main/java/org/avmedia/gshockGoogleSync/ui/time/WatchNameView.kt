package org.avmedia.gshockGoogleSync.ui.time

import WatchTemperature
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeviceThermostat
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.avmedia.gshockGoogleSync.R
import org.avmedia.gshockGoogleSync.theme.GShockTheme
import org.avmedia.gshockGoogleSync.ui.common.AppHeroCard
import org.avmedia.gshockGoogleSync.ui.common.InfoButton
import org.avmedia.gshockGoogleSync.ui.common.LocalWatchFeatureManager
import org.avmedia.gshockGoogleSync.ui.others.formatWatchModelTitle
import org.avmedia.gshockGoogleSync.ui.others.watchImageResId

@Composable
fun WatchNameView(
    watchName: String,
    homeTime: String,
    batteryLevel: Int,
    temperature: Int,
    isVoiceCommandSupported: Boolean,
    isVoiceVerbose: Boolean,
    isListening: Boolean,
    onSetVoiceVerbose: (Boolean) -> Unit,
    onStartVoiceCommand: () -> Unit,
    modifier: Modifier = Modifier,
    statusBadge: String? = null,
    isFromStore: Boolean = false,
) {
    val watchFeatureManager = LocalWatchFeatureManager.current
    val isHomeTimeSupported = watchFeatureManager.isCardSupported("home_time_card")
    val isBatteryTempSupported = watchFeatureManager.isCardSupported("battery_temperature_card")
    val isBatterySupported = watchFeatureManager.isFeatureSupported("time.battery")
    val isTempSupported = watchFeatureManager.isFeatureSupported("time.temperature")
    val telemetryAlpha = if (isFromStore) 0.6f else 1f
    val (brand, model) = formatWatchModelTitle(watchName)

    AppHeroCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerLowest),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        painter = painterResource(id = watchImageResId(watchName)),
                        contentDescription = watchName,
                        modifier = Modifier
                            .size(64.dp)
                            .padding(2.dp),
                        contentScale = ContentScale.Fit,
                    )
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    if (brand.isNotEmpty()) {
                        Text(
                            text = brand,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            letterSpacing = 1.5.sp,
                        )
                    }
                    Text(
                        text = model.ifEmpty { "G-SHOCK" },
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isFromStore) GShockTheme.semanticColors.batteryWarn
                                    else GShockTheme.semanticColors.connectedDot
                                )
                        )
                        Text(
                            text = statusBadge ?: stringResource(id = R.string.watch_status_connected),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                if (isVoiceCommandSupported) {
                    VoiceCommandTrigger(
                        isListening = isListening,
                        onClick = onStartVoiceCommand,
                    )
                }
            }

            if (isVoiceCommandSupported) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        FilterChip(
                            selected = isVoiceVerbose,
                            onClick = { onSetVoiceVerbose(!isVoiceVerbose) },
                            label = {
                                Text(
                                    text = stringResource(
                                        id = if (isVoiceVerbose) R.string.voice_feedback_on
                                        else R.string.voice_feedback_off
                                    ),
                                    style = MaterialTheme.typography.labelMedium,
                                )
                            },
                        )
                        InfoButton(
                            infoText = stringResource(id = R.string.voice_command_info),
                            dialogTitle = stringResource(id = R.string.voice_command_info_title),
                            iconSize = 18.dp,
                        )
                    }
                }
            }

            if (isBatteryTempSupported || isHomeTimeSupported) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .alpha(telemetryAlpha),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (isBatterySupported || isTempSupported) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            if (isBatterySupported) {
                                TelemetryPill(modifier = Modifier.weight(1f)) {
                                    Battery(batteryLevel = batteryLevel)
                                }
                            }
                            if (isTempSupported) {
                                TelemetryPill(modifier = Modifier.weight(1f)) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeviceThermostat,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                        tint = if (temperature >= 40) GShockTheme.semanticColors.thermalAlert
                                        else MaterialTheme.colorScheme.primary,
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    WatchTemperature(
                                        hasTemperature = true,
                                        isNormalButtonPressed = true,
                                        isConnected = true,
                                        temperature = temperature,
                                    )
                                }
                            }
                        }
                    }

                    if (isHomeTimeSupported) {
                        TelemetryPill(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Start,
                            contentPadding = PaddingValues(start = 12.dp, end = 4.dp, top = 0.dp, bottom = 0.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Public,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.primary,
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(id = R.string.home_time),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            HomeTime(
                                homeTime = homeTime,
                                textAlign = TextAlign.End,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(start = 8.dp),
                            )
                            InfoButton(
                                infoText = stringResource(id = R.string.info_home_time),
                                iconSize = 16.dp,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TelemetryPill(
    modifier: Modifier = Modifier,
    horizontalArrangement: Arrangement.Horizontal = Arrangement.Center,
    contentPadding: PaddingValues = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
    content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = GShockTheme.semanticColors.telemetryChipContainer,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(contentPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = horizontalArrangement,
            content = content,
        )
    }
}

@Composable
fun VoiceCommandTrigger(
    isListening: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.size(48.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (isListening) {
            CircularProgressIndicator(
                modifier = Modifier.size(46.dp),
                strokeWidth = 2.5.dp,
                color = MaterialTheme.colorScheme.error,
            )
        }
        FilledTonalIconButton(
            onClick = onClick,
            colors = IconButtonDefaults.filledTonalIconButtonColors(
                containerColor = if (isListening) MaterialTheme.colorScheme.errorContainer
                else MaterialTheme.colorScheme.primaryContainer,
                contentColor = if (isListening) MaterialTheme.colorScheme.onErrorContainer
                else MaterialTheme.colorScheme.onPrimaryContainer,
            ),
        ) {
            Icon(
                imageVector = Icons.Rounded.Mic,
                contentDescription = stringResource(id = R.string.voice_command),
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun PreviewWatchName() {
    org.avmedia.gshockGoogleSync.ui.common.PreviewContainer {
        WatchNameView(
            watchName = "CASIO GA-B2100",
            homeTime = "CALCUTTA",
            batteryLevel = 80,
            temperature = 31,
            isVoiceCommandSupported = true,
            isVoiceVerbose = true,
            isListening = false,
            onSetVoiceVerbose = {},
            onStartVoiceCommand = {},
        )
    }
}
