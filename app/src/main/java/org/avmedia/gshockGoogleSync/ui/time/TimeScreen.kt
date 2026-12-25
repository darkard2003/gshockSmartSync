package org.avmedia.gshockGoogleSync.ui.time

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import org.avmedia.gshockGoogleSync.R
import org.avmedia.gshockGoogleSync.core.ui.UiEffect
import org.avmedia.gshockGoogleSync.theme.GShockSmartSyncTheme
import org.avmedia.gshockGoogleSync.ui.common.AppSnackbar
import org.avmedia.gshockGoogleSync.ui.common.BusyLockContainer
import org.avmedia.gshockGoogleSync.ui.common.LocalWatchFeatureManager
import org.avmedia.gshockGoogleSync.ui.common.ScreenTitle
import org.avmedia.gshockGoogleSync.ui.common.SyncProgressBar

@Composable
fun TimeRoute(timeViewModel: TimeViewModel = hiltViewModel()) {
    val state by timeViewModel.state.collectAsState()

    LaunchedEffect(timeViewModel) {
        timeViewModel.effects.collect { effect ->
            when (effect) {
                is UiEffect.ShowSnackbar -> AppSnackbar(effect.message)
            }
        }
    }

    TimeScreen(
        state = state,
        onAction = timeViewModel::onAction,
    )
}

@Composable
fun TimeScreen(
    state: TimeState,
    onAction: (TimeAction) -> Unit,
) {
    val watchFeatureManager = LocalWatchFeatureManager.current
    val isStepCounterSupported = watchFeatureManager.isCardSupported("step_counter_card")

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(modifier = Modifier.fillMaxSize()) {
            ScreenTitle(
                text = stringResource(id = R.string.time),
                subtitle = when {
                    state.isSendingTime -> "Sending time to watch…"
                    state.isSendingTimer -> "Sending timer to watch…"
                    state.isClearingSteps -> "Clearing step history…"
                    state.isLoading -> "Syncing from watch…"
                    else -> null
                },
            )
            SyncProgressBar(visible = state.isBusy)

            BusyLockContainer(
                locked = state.isBusy,
                modifier = Modifier.weight(1f),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    WatchNameView(
                        watchName = state.watchName,
                        homeTime = state.homeTime,
                        batteryLevel = state.batteryLevel,
                        temperature = state.temperature,
                        isVoiceCommandSupported = state.isVoiceCommandSupported,
                        isVoiceVerbose = state.isVoiceVerbose,
                        isListening = state.isListening,
                        onSetVoiceVerbose = { onAction(TimeAction.SetVoiceVerbose(it)) },
                        onStartVoiceCommand = { onAction(TimeAction.StartVoiceCommand) },
                    )

                    LocalTimeView(
                        timeOffset = state.timeOffset,
                        timeZoneOption = state.timeZoneOption,
                        onSetTimeZoneOption = { onAction(TimeAction.SetTimeZoneOption(it)) },
                        onSendTimeToWatch = { onAction(TimeAction.SendTimeToWatch) },
                        enabled = !state.isBusy,
                        isSending = state.isSendingTime,
                    )

                    TimerView(
                        timerSeconds = state.timer,
                        onSetTimer = { h, m, s -> onAction(TimeAction.SetTimer(h, m, s)) },
                        onUpdateTimer = { onAction(TimeAction.UpdateTimer(it)) },
                        enabled = !state.isBusy,
                        isSending = state.isSendingTimer,
                    )

                    if (isStepCounterSupported) {
                        StepCounterView(
                            state = state,
                            onAction = onAction,
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun PreviewTimeScreen() {
    GShockSmartSyncTheme(darkTheme = true, dynamicColor = false) {
        TimeScreen(
            state = TimeState(
                watchName = "CASIO GA-B2100",
                homeTime = "CALCUTTA",
                batteryLevel = 80,
                temperature = 31,
            ),
            onAction = {},
        )
    }
}
