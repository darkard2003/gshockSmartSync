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
import org.avmedia.gshockGoogleSync.ui.common.AppButtonStyle
import org.avmedia.gshockGoogleSync.ui.common.BusyLockContainer
import org.avmedia.gshockGoogleSync.ui.common.ButtonData
import org.avmedia.gshockGoogleSync.ui.common.ButtonsRow
import org.avmedia.gshockGoogleSync.ui.common.ScreenTitle
import org.avmedia.gshockGoogleSync.ui.common.SegmentedOptionRow
import org.avmedia.gshockGoogleSync.ui.common.SyncProgressBar

@Composable
fun EventsScreen(viewModel: EventViewModel = hiltViewModel()) {
    val isManualMode by viewModel.isManualMode.collectAsState()
    var editingEventIndex by remember { mutableStateOf<Int?>(null) }
    val events by viewModel.events.collectAsState()
    val isModified by viewModel.isModified.collectAsState()
    val isSending by viewModel.isSending.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val isBusy = isLoading || isSending
    val enabledCount = events.count { it.enabled }

    editingEventIndex?.let { index ->
        if (index in events.indices) {
            ReminderEditDialog(
                event = events[index],
                onDismiss = { editingEventIndex = null },
                onSave = { updatedEvent ->
                    viewModel.updateEvent(index, updatedEvent)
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
                    isSending -> "Sending reminders to watch…"
                    isLoading && events.isEmpty() ->
                        if (isManualMode) "Syncing watch reminders…" else "Loading calendar events…"
                    else -> null
                },
                trailing = {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                    ) {
                        Text(
                            text = "$enabledCount / ${EventsModel.MAX_REMINDERS} active",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        )
                    }
                },
            )
            SyncProgressBar(visible = isBusy)

            BusyLockContainer(
                locked = isBusy,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    SegmentedOptionRow(
                        options = listOf("Calendar", stringResource(id = R.string.manual)),
                        selectedIndex = if (isManualMode) 1 else 0,
                        onOptionSelected = { index ->
                            viewModel.toggleManualMode(index == 1)
                        },
                        enabled = !isBusy,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    )

                    if (isLoading && events.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 16.dp),
                            contentAlignment = Alignment.TopStart,
                        ) {
                            Text(
                                text = if (isManualMode) "Syncing watch reminders…" else "Loading calendar events…",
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
                                eventViewModel = viewModel,
                                onEdit = if (isManualMode) { index -> editingEventIndex = index } else null,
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
                        onClick = viewModel::sendEventsToWatch,
                        enabled = !isLoading && !isSending && (!isManualMode || isModified),
                        style = AppButtonStyle.Primary,
                        icon = Icons.Rounded.EventAvailable,
                        isLoading = isSending,
                    )
                ),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
fun EventList(
    eventViewModel: EventViewModel = hiltViewModel(),
    onEdit: ((Int) -> Unit)? = null,
) {
    val events by eventViewModel.events.collectAsState()

    LaunchedEffect(Unit) {
        eventViewModel.loadEventsUnlessModified()
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        val enabledCount = events.count { it.enabled }
        events.forEachIndexed { index, event ->
            EventItem(
                title = event.title,
                period = event.getPeriodFormatted(),
                frequency = event.getFrequencyFormatted(),
                enabled = event.enabled,
                onEnabledChange = { newValue -> eventViewModel.toggleEvents(index, newValue) },
                enabledCount = enabledCount,
                maxEnabled = EventsModel.MAX_REMINDERS,
                onEdit = onEdit?.let { { it(index) } },
            )
        }
    }
}
