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
import org.avmedia.gshockGoogleSync.ui.common.ScreenTitle
import org.avmedia.gshockGoogleSync.ui.common.SyncProgressBar

@Composable
fun AlarmList(alarmViewModel: AlarmViewModel = hiltViewModel()) {
    val alarms by alarmViewModel.alarms.collectAsState()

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
                    onToggleAlarm = { isEnabled ->
                        alarmViewModel.toggleAlarm(index, isEnabled)
                    },
                    onTimeChanged = { hours, minutes ->
                        alarmViewModel.onTimeChanged(index, hours, minutes)
                    }
                )
            }
        }
    }
}

@Composable
fun AlarmsScreen(alarmViewModel: AlarmViewModel = hiltViewModel()) {
    val snackbarHostState = remember { SnackbarHostState() }
    val alarms by alarmViewModel.alarms.collectAsState()
    val isModified by alarmViewModel.isModified.collectAsState()
    val isLoading by alarmViewModel.isLoading.collectAsState()
    val isSendingToWatch by alarmViewModel.isSendingToWatch.collectAsState()
    val isSendingToPhone by alarmViewModel.isSendingToPhone.collectAsState()
    val isBusy = isLoading || isSendingToWatch || isSendingToPhone

    LaunchedEffect(alarmViewModel) {
        alarmViewModel.events.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(modifier = Modifier.fillMaxSize()) {
            ScreenTitle(
                text = stringResource(id = R.string.watch_alarms),
                subtitle = when {
                    isSendingToWatch -> "Sending alarms to watch…"
                    isSendingToPhone -> "Sending alarms to phone…"
                    isLoading && alarms.isEmpty() -> "Syncing alarms from watch…"
                    else -> "Tap any alarm time to edit"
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
                    // The H5600 family's smart alarm, as its own card above the normal alarms.
                    if (smartAlarmShown()) SmartAlarmSection()
                    AlarmList(alarmViewModel = alarmViewModel)
                    AlarmChimeSwitch(
                        isChecked = alarms.getOrNull(0)?.hasHourlyChime ?: false,
                        enabled = alarms.isNotEmpty() && !isBusy,
                        onUpdate = { isChecked -> alarmViewModel.toggleHourlyChime(isChecked) },
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }

            ButtonsRow(
                buttons = listOf(
                    ButtonData(
                        text = stringResource(id = R.string.send_alarms_to_phone),
                        onClick = { alarmViewModel.sendAlarmsToPhone() },
                        enabled = !isLoading && alarms.isNotEmpty() && !isSendingToWatch,
                        style = AppButtonStyle.Tonal,
                        icon = Icons.Rounded.PhoneAndroid,
                        isLoading = isSendingToPhone,
                    ),
                    ButtonData(
                        text = stringResource(id = R.string.send_alarms_to_watch),
                        onClick = { alarmViewModel.sendAlarmsToWatch() },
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
