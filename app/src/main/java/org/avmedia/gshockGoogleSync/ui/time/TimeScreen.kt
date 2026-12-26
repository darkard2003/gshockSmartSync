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
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import org.avmedia.gshockGoogleSync.R
import org.avmedia.gshockGoogleSync.ui.common.BusyLockContainer
import org.avmedia.gshockGoogleSync.ui.common.PreviewContainer
import org.avmedia.gshockGoogleSync.ui.common.ScreenTitle
import org.avmedia.gshockGoogleSync.ui.common.SyncProgressBar
import org.avmedia.gshockGoogleSync.ui.common.ThemePreviews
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
        state.isSendingTime -> stringResource(id = R.string.sending_time_short)
        state.isSendingTimer -> stringResource(id = R.string.sending_timer_short)
        state.updating -> stringResource(id = R.string.updating)
        mark != null -> mark.replaceFirstChar { it.uppercase() }
        else -> null
    }

    TimeContent(
        state = state,
        isTimerModified = isTimerModified,
        statusBadge = statusBadge,
        onOpenWatchList = onOpenWatchList,
        onAction = timeViewModel::onAction,
    )
}

@Composable
internal fun TimeContent(
    state: TimeState,
    isTimerModified: Boolean,
    statusBadge: String?,
    onOpenWatchList: () -> Unit,
    onAction: (TimeAction) -> Unit,
) {
    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(modifier = Modifier.fillMaxSize()) {
            TimeTitleRow(
                subtitle = when {
                    state.isSendingTime -> stringResource(id = R.string.sending_time_to_watch)
                    state.isSendingTimer -> stringResource(id = R.string.sending_timer_to_watch)
                    state.updating -> stringResource(id = R.string.syncing_from_watch)
                    else -> null
                },
                onOpenWatchList = onOpenWatchList,
            )
            SyncProgressBar(visible = state.isBusy)

            val isWriting = state.isSendingTime || state.isSendingTimer
            BusyLockContainer(
                locked = isWriting,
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
                        statusBadge = statusBadge,
                        isFromStore = state.fromStore,
                    )

                    LocalTimeView(
                        timeOffset = state.timeOffset,
                        timeZoneOption = state.timeZoneOption,
                        onSetTimeZoneOption = { onAction(TimeAction.SetTimeZoneOption(it)) },
                        onSendTimeToWatch = { onAction(TimeAction.SendTimeToWatch) },
                        enabled = !isWriting,
                        isSending = state.isSendingTime,
                    )

                    WatchFeature(id = "time.timer") {
                        TimerView(
                            timerSeconds = state.timer,
                            onSetTimer = { h, m, s -> onAction(TimeAction.SetTimer(h, m, s)) },
                            onUpdateTimer = { onAction(TimeAction.UpdateTimer(it)) },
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

@ThemePreviews
@Composable
fun PreviewTimeScreen() {
    PreviewContainer {
        TimeContent(
            state = TimeState(
                watchName = "CASIO GA-B2100",
                homeTime = "CALCUTTA",
                batteryLevel = 85,
                temperature = 25,
                timer = 300,
                isVoiceCommandSupported = true,
                isVoiceVerbose = true,
                updating = false,
                fromStore = false,
            ),
            isTimerModified = false,
            statusBadge = null,
            onOpenWatchList = {},
            onAction = {},
        )
    }
}
