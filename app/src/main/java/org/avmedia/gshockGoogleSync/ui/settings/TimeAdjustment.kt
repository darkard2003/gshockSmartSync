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
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import org.avmedia.gshockGoogleSync.R
import org.avmedia.gshockGoogleSync.ui.common.AppCard
import org.avmedia.gshockGoogleSync.ui.common.InfoButton
import org.avmedia.gshockGoogleSync.ui.common.LocalWatchFeatureManager
import org.avmedia.gshockGoogleSync.ui.common.ValueChip
import org.avmedia.gshockGoogleSync.ui.common.ValueSelectionDialog
import org.avmedia.gshockGoogleSync.ui.common.WatchFeature

@Composable
fun TimeAdjustment(
    onUpdate: (SettingsViewModel.TimeAdjustment) -> Unit,
    settingsViewModel: SettingsViewModel = hiltViewModel()
) {
    val state by settingsViewModel.state.collectAsState()
    val watchFeatureManager = LocalWatchFeatureManager.current
    val timeAdjustmentSetting =
        state.settingsMap[SettingsViewModel.TimeAdjustment::class.java] as? SettingsViewModel.TimeAdjustment
            ?: return

    AppCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.fillMaxWidth()) {
            WatchFeature(id = "time_adjustment.always_connected") {
                FineAdjustmentRow(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    value = timeAdjustmentSetting.fineAdjustment,
                    onValueChange = { newValue ->
                        onUpdate(timeAdjustmentSetting.copy(fineAdjustment = newValue))
                    }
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
                        checked = timeAdjustmentSetting.timeAdjustment,
                        onCheckedChange = { newValue ->
                            onUpdate(timeAdjustmentSetting.copy(timeAdjustment = newValue))
                        },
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
                            text = "${timeAdjustmentSetting.adjustmentTimeMinutes} m",
                            onClick = { showDialog = true },
                        )
                        if (showDialog) {
                            ValueSelectionDialog(
                                initialValue = timeAdjustmentSetting.adjustmentTimeMinutes,
                                range = 0..59,
                                onDismiss = { showDialog = false },
                                onConfirm = { newValue ->
                                    showDialog = false
                                    onUpdate(
                                        timeAdjustmentSetting.copy(
                                            adjustmentTimeMinutes = newValue
                                        )
                                    )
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
                    value = timeAdjustmentSetting.fineAdjustment,
                    onValueChange = { newValue ->
                        onUpdate(timeAdjustmentSetting.copy(fineAdjustment = newValue))
                    }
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
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stringResource(id = R.string.notify_me),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    AppSwitch(
                        checked = timeAdjustmentSetting.timeAdjustmentNotifications,
                        onCheckedChange = { newValue ->
                            onUpdate(timeAdjustmentSetting.copy(timeAdjustmentNotifications = newValue))
                        },
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun PreviewTimeAdjustment() {
    TimeAdjustment(onUpdate = {})
}
