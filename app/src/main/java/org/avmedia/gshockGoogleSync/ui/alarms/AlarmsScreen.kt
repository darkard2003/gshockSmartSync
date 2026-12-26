package org.avmedia.gshockGoogleSync.ui.alarms

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Watch
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import org.avmedia.gshockGoogleSync.R
import org.avmedia.gshockGoogleSync.ui.common.AppButtonStyle
import org.avmedia.gshockGoogleSync.ui.common.BusyLockContainer
import org.avmedia.gshockGoogleSync.ui.common.ButtonData
import org.avmedia.gshockGoogleSync.ui.common.ButtonsRow
import org.avmedia.gshockGoogleSync.ui.common.PreviewContainer
import org.avmedia.gshockGoogleSync.ui.common.ScreenTitle
import org.avmedia.gshockGoogleSync.ui.common.SyncProgressBar
import org.avmedia.gshockGoogleSync.ui.common.ThemePreviews
import org.avmedia.gshockapi.model.Alarm

@Composable
fun AlarmList(alarmViewModel: AlarmViewModel = hiltViewModel()) {
    val alarms by alarmViewModel.alarms.collectAsState()
    AlarmListContent(
        alarms = alarms,
        onToggleAlarm = alarmViewModel::toggleAlarm,
        onTimeChanged = alarmViewModel::onTimeChanged,
    )
}

@Composable
internal fun AlarmListContent(
    alarms: List<Alarm>,
    onToggleAlarm: (Int, Boolean) -> Unit,
    onTimeChanged: (Int, Int, Int) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        alarms.forEachIndexed { index, alarm ->
            key(index) {
                AlarmItem(
                    hours = alarm.hour,
                    minutes = alarm.minute,
                    isAlarmEnabled = alarm.enabled,
                    name = alarm.name,
                    onToggleAlarm = { isEnabled -> onToggleAlarm(index, isEnabled) },
                    onTimeChanged = { hours, minutes -> onTimeChanged(index, hours, minutes) },
                )
            }
        }
    }
}

@Composable
fun AlarmsScreen(alarmViewModel: AlarmViewModel = hiltViewModel()) {
    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(alarmViewModel) {
        alarmViewModel.events.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }
    val alarms by alarmViewModel.alarms.collectAsState()
    val isModified by alarmViewModel.isModified.collectAsState()
    val isLoading by alarmViewModel.isLoading.collectAsState()
    val isSendingToWatch by alarmViewModel.isSendingToWatch.collectAsState()
    val isSendingToPhone by alarmViewModel.isSendingToPhone.collectAsState()
    AlarmsContent(
        alarms = alarms,
        isModified = isModified,
        isLoading = isLoading,
        isSendingToWatch = isSendingToWatch,
        isSendingToPhone = isSendingToPhone,
        snackbarHostState = snackbarHostState,
        smartAlarmSlot = {
            // The H5600 family's smart alarm, as its own card above the normal alarms.
            if (smartAlarmShown()) SmartAlarmSection()
        },
        onToggleAlarm = alarmViewModel::toggleAlarm,
        onTimeChanged = alarmViewModel::onTimeChanged,
        onToggleHourlyChime = alarmViewModel::toggleHourlyChime,
        onSendToPhone = alarmViewModel::sendAlarmsToPhone,
        onSendToWatch = alarmViewModel::sendAlarmsToWatch,
    )
}

@Composable
internal fun AlarmsContent(
    alarms: List<Alarm>,
    isModified: Boolean,
    isLoading: Boolean,
    isSendingToWatch: Boolean,
    isSendingToPhone: Boolean,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    smartAlarmSlot: @Composable () -> Unit = {},
    onToggleAlarm: (Int, Boolean) -> Unit,
    onTimeChanged: (Int, Int, Int) -> Unit,
    onToggleHourlyChime: (Boolean) -> Unit,
    onSendToPhone: () -> Unit,
    onSendToWatch: () -> Unit,
) {
    val isBusy = isLoading || isSendingToWatch || isSendingToPhone

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(modifier = Modifier.fillMaxSize()) {
            ScreenTitle(
                text = stringResource(id = R.string.watch_alarms),
                subtitle = when {
                    isSendingToWatch -> stringResource(id = R.string.sending_alarms_to_watch)
                    isSendingToPhone -> stringResource(id = R.string.sending_alarms_to_phone)
                    isLoading && alarms.isEmpty() -> stringResource(id = R.string.syncing_alarms_from_watch)
                    else -> stringResource(id = R.string.tap_alarm_to_edit)
                },
            )
            SyncProgressBar(visible = isBusy)

            BusyLockContainer(
                locked = isBusy,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    smartAlarmSlot()
                    AlarmListContent(
                        alarms = alarms,
                        onToggleAlarm = onToggleAlarm,
                        onTimeChanged = onTimeChanged,
                    )
                    AlarmChimeSwitch(
                        isChecked = alarms.getOrNull(0)?.hasHourlyChime ?: false,
                        enabled = alarms.isNotEmpty() && !isBusy,
                        onUpdate = onToggleHourlyChime,
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }

            ButtonsRow(
                buttons = listOf(
                    ButtonData(
                        text = stringResource(id = R.string.send_alarms_to_phone),
                        onClick = onSendToPhone,
                        enabled = !isLoading && alarms.isNotEmpty() && !isSendingToWatch,
                        style = AppButtonStyle.Tonal,
                        icon = Icons.Rounded.PhoneAndroid,
                        isLoading = isSendingToPhone,
                    ),
                    ButtonData(
                        text = stringResource(id = R.string.send_alarms_to_watch),
                        onClick = onSendToWatch,
                        enabled = isModified && !isLoading && !isSendingToPhone,
                        style = AppButtonStyle.Primary,
                        icon = Icons.Rounded.Watch,
                        isLoading = isSendingToWatch,
                    ),
                ),
                modifier = Modifier.fillMaxWidth(),
            )

            SnackbarHost(hostState = snackbarHostState)
        }
    }
}

@ThemePreviews
@Composable
private fun AlarmsScreenPreview() {
    PreviewContainer {
        AlarmsContent(
            alarms = listOf(
                Alarm(7, 45, enabled = true, hasHourlyChime = true, name = "Morning"),
                Alarm(3, 10, enabled = false, hasHourlyChime = false, name = null),
                Alarm(12, 0, enabled = false, hasHourlyChime = false, name = null),
                Alarm(18, 30, enabled = true, hasHourlyChime = false, name = "Gym"),
                Alarm(22, 0, enabled = false, hasHourlyChime = false, name = null),
            ),
            isModified = true,
            isLoading = false,
            isSendingToWatch = false,
            isSendingToPhone = false,
            onToggleAlarm = { _, _ -> },
            onTimeChanged = { _, _, _ -> },
            onToggleHourlyChime = {},
            onSendToPhone = {},
            onSendToWatch = {},
        )
    }
}
