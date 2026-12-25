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
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import org.avmedia.gshockGoogleSync.R
import org.avmedia.gshockGoogleSync.core.ui.UiEffect
import org.avmedia.gshockGoogleSync.ui.common.AppButtonStyle
import org.avmedia.gshockGoogleSync.ui.common.AppSnackbar
import org.avmedia.gshockGoogleSync.ui.common.BusyLockContainer
import org.avmedia.gshockGoogleSync.ui.common.ButtonData
import org.avmedia.gshockGoogleSync.ui.common.ButtonsRow
import org.avmedia.gshockGoogleSync.ui.common.ScreenTitle
import org.avmedia.gshockGoogleSync.ui.common.SyncProgressBar
import org.avmedia.gshockapi.model.Alarm

@Composable
fun AlarmsRoute(alarmViewModel: AlarmViewModel = hiltViewModel()) {
    val state by alarmViewModel.uiState.collectAsState()

    LaunchedEffect(alarmViewModel) {
        alarmViewModel.effects.collect { effect ->
            when (effect) {
                is UiEffect.ShowSnackbar -> AppSnackbar(effect.message)
            }
        }
    }

    AlarmsScreen(
        state = state,
        onIntent = alarmViewModel::onIntent,
    )
}

@Composable
fun AlarmList(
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
fun AlarmsScreen(
    state: AlarmsUiState,
    onIntent: (AlarmIntent) -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            ScreenTitle(
                text = stringResource(id = R.string.watch_alarms),
                subtitle = when {
                    state.isSendingToWatch -> "Sending alarms to watch…"
                    state.isSendingToPhone -> "Sending alarms to phone…"
                    state.isLoading && state.alarms.isEmpty() -> "Syncing alarms from watch…"
                    else -> "Tap any alarm time to edit"
                },
            )
            SyncProgressBar(visible = state.isBusy)

            BusyLockContainer(
                locked = state.isBusy,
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
                    AlarmList(
                        alarms = state.alarms,
                        onToggleAlarm = { index, enabled ->
                            onIntent(AlarmIntent.ToggleAlarm(index, enabled))
                        },
                        onTimeChanged = { index, hours, minutes ->
                            onIntent(AlarmIntent.ChangeTime(index, hours, minutes))
                        },
                    )

                    AlarmChimeSwitch(
                        isChecked = state.isHourlyChimeEnabled,
                        enabled = state.alarms.isNotEmpty() && !state.isBusy,
                        onUpdate = { isChecked -> onIntent(AlarmIntent.ToggleHourlyChime(isChecked)) },
                    )

                    Spacer(modifier = Modifier.height(12.dp))
                }
            }

            ButtonsRow(
                buttons = listOf(
                    ButtonData(
                        text = stringResource(id = R.string.send_alarms_to_phone),
                        onClick = { onIntent(AlarmIntent.SendToPhone) },
                        style = AppButtonStyle.Tonal,
                        icon = Icons.Rounded.PhoneAndroid,
                        enabled = !state.isLoading && state.alarms.isNotEmpty() && !state.isSendingToWatch,
                        isLoading = state.isSendingToPhone,
                    ),
                    ButtonData(
                        text = stringResource(id = R.string.send_alarms_to_watch),
                        onClick = { onIntent(AlarmIntent.SendToWatch) },
                        style = AppButtonStyle.Primary,
                        icon = Icons.Rounded.Watch,
                        enabled = !state.isLoading && state.alarms.isNotEmpty() && !state.isSendingToPhone,
                        isLoading = state.isSendingToWatch,
                    ),
                )
            )
        }
    }
}
