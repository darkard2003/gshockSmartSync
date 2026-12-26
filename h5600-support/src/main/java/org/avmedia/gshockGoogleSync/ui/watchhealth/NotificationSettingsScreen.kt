package org.avmedia.gshockGoogleSync.ui.watchhealth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import org.avmedia.gshockGoogleSync.h5600.R
import org.avmedia.gshockGoogleSync.ui.common.AppCardGroup
import org.avmedia.gshockGoogleSync.ui.common.AppSubScreen
import org.avmedia.gshockGoogleSync.ui.common.ButtonData
import org.avmedia.gshockGoogleSync.ui.common.ButtonsRow
import org.avmedia.gshockGoogleSync.ui.common.CardGroupDivider
import org.avmedia.gshockGoogleSync.ui.common.SectionHeader
import org.avmedia.gshockGoogleSync.ui.common.SegmentedOptionRow
import org.avmedia.gshockGoogleSync.ui.common.SoundTogglePill
import org.avmedia.gshockGoogleSync.ui.common.SubScreenPreviewWrapper
import org.avmedia.gshockGoogleSync.ui.common.ThemePreviews
import org.avmedia.gshockGoogleSync.ui.common.VibrationTogglePill
import org.avmedia.gshockapi.io.NotificationSoundCodec

private enum class Picker { Pattern }

private val TOGGLE_COLUMN_WIDTH = 56.dp

/** Sound and vibration mode, per-event pills and the sound pattern (0x42); language and off at night (0x3D). */
@Composable
fun NotificationSettingsScreen(
    onBack: () -> Unit,
    viewModel: NotificationSettingsViewModel = hiltViewModel(),
) {
    val ui by viewModel.ui.collectAsState()
    NotificationSettingsContent(ui, onBack, viewModel)
}

@Composable
fun NotificationSettingsContent(
    ui: NotificationSettingsUi,
    onBack: () -> Unit,
    viewModel: NotificationSettingsViewModel,
) = NotificationSettingsContent(
    ui = ui,
    onBack = onBack,
    onSoundMode = viewModel::setSoundMode,
    onVibrationMode = viewModel::setVibrationMode,
    onSoundEvent = viewModel::setSoundEvent,
    onVibrationEvent = viewModel::setVibrationEvent,
    onPattern = viewModel::setPattern,
    onRefresh = viewModel::refresh,
)

@Composable
internal fun NotificationSettingsContent(
    ui: NotificationSettingsUi,
    onBack: () -> Unit,
    onSoundMode: (Int) -> Unit,
    onVibrationMode: (Int) -> Unit,
    onSoundEvent: (Int, Boolean) -> Unit,
    onVibrationEvent: (Int, Boolean) -> Unit,
    onPattern: (Int) -> Unit,
    onRefresh: () -> Unit,
) {
    var picker by remember { mutableStateOf<Picker?>(null) }
    val can = !ui.working
    val s = ui.sounds
    AppSubScreen(title = "Notification settings", onBack = onBack) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = NOTIFICATION_SOUNDS_INTRO,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
            )
            AppCardGroup {
                ModeRowContent("Sound", s?.soundMode, can && s != null, onSoundMode)
                CardGroupDivider()
                ModeRowContent("Vibration", s?.vibrationMode, can && s != null, onVibrationMode)
                // The GBX-H5600 sends no pattern byte: the row is hidden then (a read that failed still shows "-").
                if (s == null || s.pattern != null) {
                    CardGroupDivider()
                    ValueRowContent(
                        title = "Sound pattern",
                        value = s?.pattern?.let { NotificationSoundCodec.PATTERNS[it] } ?: "-",
                        enabled = can && s != null,
                    ) { picker = Picker.Pattern }
                }
            }
            val soundCustom = s?.soundMode == NotificationSoundCodec.CUSTOM
            val vibrationCustom = s?.vibrationMode == NotificationSoundCodec.CUSTOM
            // Per-event toggles only in Custom: in Off or On they do nothing and only looked like "all off".
            if (s != null && (soundCustom || vibrationCustom)) {
                SectionHeader(
                    title = "Custom: choose per event",
                    modifier = Modifier.padding(start = 4.dp, top = 4.dp, bottom = 0.dp),
                )
                AppCardGroup {
                    EventMatrixHeader(showSound = soundCustom, showVibration = vibrationCustom)
                    NotificationSoundCodec.EVENTS.forEachIndexed { event, name ->
                        CardGroupDivider()
                        EventRowContent(
                            name = name,
                            sound = if (soundCustom) s.soundOn(event) else null,
                            vibration = if (vibrationCustom) s.vibrationOn(event) else null,
                            enabled = can,
                            onSound = { onSoundEvent(event, it) },
                            onVibration = { onVibrationEvent(event, it) },
                        )
                    }
                }
            }
            val text = if (ui.working) "Talking to the watch..." else ui.message
            if (text != null) {
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
                )
            }
        }
        ButtonsRow(buttons = listOf(ButtonData("Read again", onRefresh, enabled = can)))
    }
    val close = { picker = null }
    when (picker) {
        Picker.Pattern -> s?.pattern?.let { current -> ChoiceDialog("Sound pattern", NotificationSoundCodec.PATTERNS, current, { close(); onPattern(it) }, close) } ?: Unit
        null -> Unit
    }
}

@ThemePreviews
@Composable
private fun NotificationSettingsScreenPreview() {
    SubScreenPreviewWrapper {
        NotificationSettingsContent(
            ui = NotificationSettingsUi(
                sounds = NotificationSoundCodec.Setting(
                    NotificationSoundCodec.CUSTOM,
                    NotificationSoundCodec.CUSTOM,
                    0x0105,
                    0x4002,
                    2,
                ),
                message = "Sound pattern saved.",
            ),
            onBack = {},
            onSoundMode = {},
            onVibrationMode = {},
            onSoundEvent = { _, _ -> },
            onVibrationEvent = { _, _ -> },
            onPattern = {},
            onRefresh = {},
        )
    }
}

internal const val NOTIFICATION_SOUNDS_INTRO =
    "How the watch beeps and vibrates for calls, notifications, alerts, timers, the step reminder and the goal."

/** The three modes in the order a person reads them; the values are the watch's (0 off, 2 on, 1 custom). */
internal val MODE_CHOICES = listOf(0 to "Off", 2 to "All events", NotificationSoundCodec.CUSTOM to "Custom")

@Composable
private fun ModeRowContent(title: String, mode: Int?, enabled: Boolean, onChoose: (Int) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        SegmentedOptionRow(
            options = MODE_CHOICES.map { it.second },
            selectedIndex = MODE_CHOICES.indexOfFirst { it.first == mode },
            onOptionSelected = { index -> onChoose(MODE_CHOICES[index].first) },
            enabled = enabled,
        )
    }
}

@Composable
private fun EventMatrixHeader(showSound: Boolean, showVibration: Boolean) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = stringResource(R.string.notification_matrix_event),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (showSound) {
            Text(
                text = stringResource(R.string.notification_matrix_sound),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.width(TOGGLE_COLUMN_WIDTH),
            )
        }
        if (showVibration) {
            Text(
                text = stringResource(R.string.notification_matrix_vibrate),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.width(TOGGLE_COLUMN_WIDTH),
            )
        }
    }
}

/** One event row with compact icon toggle pills; a null pill is not shown (its mode is not Custom). */
@Composable
private fun EventRowContent(
    name: String,
    sound: Boolean?,
    vibration: Boolean?,
    enabled: Boolean,
    onSound: (Boolean) -> Unit,
    onVibration: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = name,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        if (sound != null) {
            Box(
                modifier = Modifier.width(TOGGLE_COLUMN_WIDTH),
                contentAlignment = Alignment.Center,
            ) {
                SoundTogglePill(
                    checked = sound,
                    onCheckedChange = onSound,
                    contentDescription = stringResource(R.string.notification_toggle_sound_cd, name),
                    enabled = enabled,
                )
            }
        }
        if (vibration != null) {
            Box(
                modifier = Modifier.width(TOGGLE_COLUMN_WIDTH),
                contentAlignment = Alignment.Center,
            ) {
                VibrationTogglePill(
                    checked = vibration,
                    onCheckedChange = onVibration,
                    contentDescription = stringResource(R.string.notification_toggle_vibration_cd, name),
                    enabled = enabled,
                )
            }
        }
    }
}
