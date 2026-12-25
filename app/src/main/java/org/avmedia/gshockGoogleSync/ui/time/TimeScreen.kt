package org.avmedia.gshockGoogleSync.ui.time

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Watch
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import org.avmedia.gshockGoogleSync.R
import org.avmedia.gshockGoogleSync.theme.GShockSmartSyncTheme
import org.avmedia.gshockGoogleSync.ui.common.BusyLockContainer
import org.avmedia.gshockGoogleSync.ui.common.ScreenTitle
import org.avmedia.gshockGoogleSync.ui.common.SyncProgressBar
import org.avmedia.gshockGoogleSync.ui.common.WatchFeature

@Composable
fun TimeScreen(
    onOpenWatchList: () -> Unit = {},
    timeViewModel: TimeViewModel = hiltViewModel(),
) {
    val state by timeViewModel.state.collectAsState()
    val isTimerModified by timeViewModel.isTimerModified.collectAsState()

    val mark = HomeSnapshotStore.mark(state, System.currentTimeMillis())
    val statusBadge = when {
        state.isSendingTime -> "Sending time…"
        state.isSendingTimer -> "Sending timer…"
        state.updating -> stringResource(id = R.string.updating)
        mark != null -> mark.replaceFirstChar { it.uppercase() }
        else -> null
    }

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(modifier = Modifier.fillMaxSize()) {
            TimeTitleRow(
                subtitle = when {
                    state.isSendingTime -> "Sending time to watch…"
                    state.isSendingTimer -> "Sending timer to watch…"
                    state.updating -> "Syncing from watch…"
                    else -> null
                },
                onOpenWatchList = onOpenWatchList,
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
                        onSetVoiceVerbose = { timeViewModel.onAction(TimeAction.SetVoiceVerbose(it)) },
                        onStartVoiceCommand = { timeViewModel.onAction(TimeAction.StartVoiceCommand) },
                        statusBadge = statusBadge,
                    )

                    LocalTimeView(
                        timeOffset = state.timeOffset,
                        timeZoneOption = state.timeZoneOption,
                        onSetTimeZoneOption = { timeViewModel.onAction(TimeAction.SetTimeZoneOption(it)) },
                        onSendTimeToWatch = { timeViewModel.onAction(TimeAction.SendTimeToWatch) },
                        enabled = !state.isBusy,
                        isSending = state.isSendingTime,
                    )

                    WatchFeature(id = "time.timer") {
                        TimerView(
                            timerSeconds = state.timer,
                            onSetTimer = { h, m, s -> timeViewModel.onAction(TimeAction.SetTimer(h, m, s)) },
                            onUpdateTimer = { timeViewModel.onAction(TimeAction.UpdateTimer(it)) },
                            enabled = !state.isBusy && isTimerModified,
                            isSending = state.isSendingTimer,
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }
}

/** The title row of the Time tab: the watch list button top left ("Watches") and the title beside it. */
@Composable
internal fun TimeTitleRow(
    subtitle: String? = null,
    onOpenWatchList: () -> Unit,
) {
    ScreenTitle(
        text = stringResource(id = R.string.time),
        subtitle = subtitle,
        leading = {
            IconButton(onClick = onOpenWatchList) {
                Icon(
                    imageVector = Icons.Rounded.Watch,
                    contentDescription = stringResource(id = R.string.watches),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        },
    )
}

@Preview(showBackground = true)
@Composable
fun PreviewTimeScreen() {
    GShockSmartSyncTheme(darkTheme = true, dynamicColor = false) {
        Surface(color = MaterialTheme.colorScheme.background) {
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
}
