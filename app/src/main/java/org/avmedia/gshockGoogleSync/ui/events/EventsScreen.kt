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
import org.avmedia.gshockGoogleSync.ui.common.PreviewContainer
import org.avmedia.gshockGoogleSync.ui.common.ScreenTitle
import org.avmedia.gshockGoogleSync.ui.common.SegmentedOptionRow
import org.avmedia.gshockGoogleSync.ui.common.SyncProgressBar
import org.avmedia.gshockGoogleSync.ui.common.ThemePreviews
import org.avmedia.gshockapi.model.Event
import org.avmedia.gshockapi.model.EventDate
import org.avmedia.gshockapi.model.RepeatPeriod
import java.time.Month

@Composable
fun EventsScreen(viewModel: EventViewModel = hiltViewModel()) {
    val isManualMode by viewModel.isManualMode.collectAsState()
    var editingEventIndex by remember { mutableStateOf<Int?>(null) }
    val events by viewModel.events.collectAsState()
    val isModified by viewModel.isModified.collectAsState()
    val isSending by viewModel.isSending.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    LaunchedEffect(Unit) {
        viewModel.loadEventsUnlessModified()
    }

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

    EventsContent(
        events = events,
        isManualMode = isManualMode,
        isModified = isModified,
        isLoading = isLoading,
        isSending = isSending,
        onToggleManualMode = viewModel::toggleManualMode,
        onToggleEvent = viewModel::toggleEvents,
        onEditEvent = { index -> editingEventIndex = index },
        onSendToWatch = viewModel::sendEventsToWatch,
    )
}

@Composable
internal fun EventsContent(
    events: List<Event>,
    isManualMode: Boolean,
    isModified: Boolean,
    isLoading: Boolean,
    isSending: Boolean,
    onToggleManualMode: (Boolean) -> Unit,
    onToggleEvent: (Int, Boolean) -> Unit,
    onEditEvent: (Int) -> Unit,
    onSendToWatch: () -> Unit,
) {
    val isBusy = isLoading || isSending
    val enabledCount = events.count { it.enabled }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            ScreenTitle(
                text = stringResource(id = R.string.events),
                subtitle = when {
                    isSending -> stringResource(id = R.string.sending_reminders_to_watch)
                    isLoading && events.isEmpty() ->
                        if (isManualMode) stringResource(id = R.string.syncing_watch_reminders)
                        else stringResource(id = R.string.loading_calendar_events)
                    else -> null
                },
                trailing = {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier.padding(end = 12.dp),
                    ) {
                        Text(
                            text = stringResource(
                                id = R.string.reminders_active_count,
                                enabledCount,
                                EventsModel.MAX_REMINDERS,
                            ),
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
                        options = listOf(
                            stringResource(id = R.string.calendar),
                            stringResource(id = R.string.manual),
                        ),
                        selectedIndex = if (isManualMode) 1 else 0,
                        onOptionSelected = { index -> onToggleManualMode(index == 1) },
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
                                text = if (isManualMode) stringResource(id = R.string.syncing_watch_reminders)
                                else stringResource(id = R.string.loading_calendar_events),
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
                            EventListContent(
                                events = events,
                                onToggleEvent = onToggleEvent,
                                onEdit = if (isManualMode) onEditEvent else null,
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
                        onClick = onSendToWatch,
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

    EventListContent(
        events = events,
        onToggleEvent = eventViewModel::toggleEvents,
        onEdit = onEdit,
    )
}

@Composable
internal fun EventListContent(
    events: List<Event>,
    onToggleEvent: (Int, Boolean) -> Unit,
    onEdit: ((Int) -> Unit)? = null,
) {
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
                onEnabledChange = { newValue -> onToggleEvent(index, newValue) },
                enabledCount = enabledCount,
                maxEnabled = EventsModel.MAX_REMINDERS,
                onEdit = onEdit?.let { { it(index) } },
            )
        }
    }
}

@ThemePreviews
@Composable
private fun EventsScreenPreview() {
    PreviewContainer {
        EventsContent(
            events = listOf(
                Event(
                    "Dentist appointment",
                    EventDate(2026, Month.DECEMBER, 28),
                    null,
                    repeatPeriod = RepeatPeriod.NEVER,
                    daysOfWeek = null,
                    enabled = true,
                    incompatible = false,
                ),
                Event(
                    "Birthday",
                    EventDate(2027, Month.JANUARY, 6),
                    null,
                    repeatPeriod = RepeatPeriod.YEARLY,
                    daysOfWeek = null,
                    enabled = true,
                    incompatible = false,
                ),
                Event(
                    "Rent due",
                    EventDate(2027, Month.JANUARY, 1),
                    null,
                    repeatPeriod = RepeatPeriod.MONTHLY,
                    daysOfWeek = null,
                    enabled = true,
                    incompatible = false,
                ),
                Event(
                    "",
                    EventDate(2026, Month.DECEMBER, 26),
                    null,
                    repeatPeriod = RepeatPeriod.NEVER,
                    daysOfWeek = null,
                    enabled = false,
                    incompatible = false,
                ),
                Event(
                    "",
                    EventDate(2026, Month.DECEMBER, 26),
                    null,
                    repeatPeriod = RepeatPeriod.NEVER,
                    daysOfWeek = null,
                    enabled = false,
                    incompatible = false,
                ),
            ),
            isManualMode = false,
            isModified = false,
            isLoading = false,
            isSending = false,
            onToggleManualMode = {},
            onToggleEvent = { _, _ -> },
            onEditEvent = {},
            onSendToWatch = {},
        )
    }
}
