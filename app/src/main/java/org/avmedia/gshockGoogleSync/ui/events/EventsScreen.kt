package org.avmedia.gshockGoogleSync.ui.events

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import org.avmedia.gshockGoogleSync.core.ui.UiEffect
import org.avmedia.gshockGoogleSync.ui.common.AppButtonStyle
import org.avmedia.gshockGoogleSync.ui.common.AppSnackbar
import org.avmedia.gshockGoogleSync.ui.common.BusyLockContainer
import org.avmedia.gshockGoogleSync.ui.common.ButtonData
import org.avmedia.gshockGoogleSync.ui.common.ButtonsRow
import org.avmedia.gshockGoogleSync.ui.common.ScreenTitle
import org.avmedia.gshockGoogleSync.ui.common.SegmentedOptionRow
import org.avmedia.gshockGoogleSync.ui.common.SyncProgressBar
import org.avmedia.gshockapi.model.Event

@Composable
fun EventsRoute(viewModel: EventViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsState()

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is UiEffect.ShowSnackbar -> AppSnackbar(effect.message)
            }
        }
    }

    EventsScreen(
        state = state,
        onIntent = viewModel::onIntent,
    )
}

@Composable
fun EventsScreen(
    state: EventsUiState,
    onIntent: (EventIntent) -> Unit,
) {
    var editingEventIndex by remember { mutableStateOf<Int?>(null) }

    editingEventIndex?.let { index ->
        if (index in state.events.indices) {
            ReminderEditDialog(
                event = state.events[index],
                onDismiss = { editingEventIndex = null },
                onSave = { updatedEvent ->
                    onIntent(EventIntent.UpdateEvent(index, updatedEvent))
                    editingEventIndex = null
                }
            )
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            ScreenTitle(
                text = stringResource(id = R.string.events),
                subtitle = when {
                    state.isSending -> "Sending reminders to watch…"
                    state.isLoading && state.events.isEmpty() ->
                        if (state.isManualMode) "Syncing watch reminders…" else "Loading calendar events…"
                    else -> null
                },
                trailing = {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                    ) {
                        Text(
                            text = "${state.enabledCount} / ${state.maxReminders} active",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        )
                    }
                },
            )
            SyncProgressBar(visible = state.isBusy)

            BusyLockContainer(
                locked = state.isBusy,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    SegmentedOptionRow(
                        options = listOf("Calendar", stringResource(id = R.string.manual)),
                        selectedIndex = if (state.isManualMode) 1 else 0,
                        onOptionSelected = { index ->
                            onIntent(EventIntent.ToggleManualMode(index == 1))
                        },
                        enabled = !state.isBusy,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    )

                    if (state.isLoading && state.events.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 16.dp),
                            contentAlignment = Alignment.TopStart,
                        ) {
                            Text(
                                text = if (state.isManualMode) "Syncing watch reminders…" else "Loading calendar events…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                        ) {
                            EventList(
                                events = state.events,
                                enabledCount = state.enabledCount,
                                maxEnabled = state.maxReminders,
                                onToggle = { index, enabled ->
                                    onIntent(EventIntent.ToggleEvent(index, enabled))
                                },
                                onEdit = if (state.isManualMode) { index -> editingEventIndex = index } else null,
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                        }
                    }
                }
            }

            ButtonsRow(
                buttons = listOf(
                    ButtonData(
                        text = stringResource(id = R.string.send_events_to_watch),
                        onClick = { onIntent(EventIntent.SendToWatch) },
                        style = AppButtonStyle.Primary,
                        icon = Icons.Rounded.EventAvailable,
                        enabled = !state.isLoading,
                        isLoading = state.isSending,
                    )
                )
            )
        }
    }
}

@Composable
fun EventList(
    events: List<Event>,
    enabledCount: Int,
    onToggle: (Int, Boolean) -> Unit,
    maxEnabled: Int = EventsModel.MAX_REMINDERS,
    onEdit: ((Int) -> Unit)? = null,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        events.forEachIndexed { index, event ->
            EventItem(
                title = event.title,
                period = event.getPeriodFormatted(),
                frequency = event.getFrequencyFormatted(),
                enabled = event.enabled,
                onEnabledChange = { newValue -> onToggle(index, newValue) },
                enabledCount = enabledCount,
                maxEnabled = maxEnabled,
                onEdit = if (onEdit != null) { { onEdit(index) } } else null,
            )
        }
    }
}
