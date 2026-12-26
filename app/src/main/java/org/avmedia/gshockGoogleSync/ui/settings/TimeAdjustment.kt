package org.avmedia.gshockGoogleSync.ui.settings

import AppSwitch
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import org.avmedia.gshockGoogleSync.R
import org.avmedia.gshockGoogleSync.ui.common.AppCard
import org.avmedia.gshockGoogleSync.ui.common.InfoButton
import org.avmedia.gshockGoogleSync.ui.common.LocalWatchFeatureManager
import org.avmedia.gshockGoogleSync.ui.common.PreviewContainer
import org.avmedia.gshockGoogleSync.ui.common.ThemePreviews
import org.avmedia.gshockGoogleSync.ui.common.ValueChip
import org.avmedia.gshockGoogleSync.ui.common.ValueSelectionDialog
import org.avmedia.gshockGoogleSync.ui.common.WatchFeature

@Composable
fun TimeAdjustment(
    onUpdate: (SettingsViewModel.TimeAdjustment) -> Unit,
    settingsViewModel: SettingsViewModel = hiltViewModel()
) {
    val state by settingsViewModel.state.collectAsState()
    val timeAdjustmentSetting =
        state.settingsMap[SettingsViewModel.TimeAdjustment::class.java] as? SettingsViewModel.TimeAdjustment
            ?: return

    TimeAdjustmentContent(
        timeAdjustment = timeAdjustmentSetting.timeAdjustment,
        adjustmentTimeMinutes = timeAdjustmentSetting.adjustmentTimeMinutes,
        fineAdjustment = timeAdjustmentSetting.fineAdjustment,
        notifyMe = timeAdjustmentSetting.timeAdjustmentNotifications,
        onTimeAdjustmentChange = { onUpdate(timeAdjustmentSetting.copy(timeAdjustment = it)) },
        onAdjustmentMinutesChange = { onUpdate(timeAdjustmentSetting.copy(adjustmentTimeMinutes = it)) },
        onFineAdjustmentChange = { onUpdate(timeAdjustmentSetting.copy(fineAdjustment = it)) },
        onNotifyMeChange = { onUpdate(timeAdjustmentSetting.copy(timeAdjustmentNotifications = it)) },
    )
}

@Composable
internal fun TimeAdjustmentContent(
    timeAdjustment: Boolean,
    adjustmentTimeMinutes: Int,
    fineAdjustment: Int,
    notifyMe: Boolean,
    onTimeAdjustmentChange: (Boolean) -> Unit,
    onAdjustmentMinutesChange: (Int) -> Unit,
    onFineAdjustmentChange: (Int) -> Unit,
    onNotifyMeChange: (Boolean) -> Unit,
) {
    val watchFeatureManager = LocalWatchFeatureManager.current

    AppCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.fillMaxWidth()) {
            WatchFeature(id = "time_adjustment.always_connected") {
                FineAdjustmentRow(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    value = fineAdjustment,
                    onValueChange = onFineAdjustmentChange,
                )
            }

            if (!watchFeatureManager.isFeatureSupported("time_adjustment.always_connected")) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = stringResource(id = R.string.time_adjustment),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        InfoButton(infoText = stringResource(id = R.string.time_adjustment_info))
                    }
                    AppSwitch(
                        checked = timeAdjustment,
                        onCheckedChange = onTimeAdjustmentChange,
                    )
                }

                WatchFeature(id = "time_adjustment.minutes") {
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = stringResource(id = R.string.adjustment_time_minutes),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            InfoButton(infoText = stringResource(id = R.string.adjustment_time_info))
                        }

                        var showDialog by remember { mutableStateOf(false) }

                        ValueChip(
                            text = "$adjustmentTimeMinutes m",
                            onClick = { showDialog = true },
                        )
                        if (showDialog) {
                            ValueSelectionDialog(
                                initialValue = adjustmentTimeMinutes,
                                range = 0..59,
                                onDismiss = { showDialog = false },
                                onConfirm = { newValue ->
                                    showDialog = false
                                    onAdjustmentMinutesChange(newValue)
                                },
                                title = stringResource(R.string.when_to_run),
                                label = stringResource(R.string.minutes_between_0_and_59),
                                unit = "m"
                            )
                        }
                    }
                }

                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                )

                FineAdjustmentRow(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    value = fineAdjustment,
                    onValueChange = onFineAdjustmentChange,
                )

                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = stringResource(id = R.string.notify_me),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    AppSwitch(
                        checked = notifyMe,
                        onCheckedChange = onNotifyMeChange,
                    )
                }
            }
        }
    }
}

@ThemePreviews
@Composable
fun PreviewTimeAdjustment() {
    PreviewContainer {
        TimeAdjustmentContent(
            timeAdjustment = true,
            adjustmentTimeMinutes = 30,
            fineAdjustment = 0,
            notifyMe = true,
            onTimeAdjustmentChange = {},
            onAdjustmentMinutesChange = {},
            onFineAdjustmentChange = {},
            onNotifyMeChange = {},
        )
    }
}
