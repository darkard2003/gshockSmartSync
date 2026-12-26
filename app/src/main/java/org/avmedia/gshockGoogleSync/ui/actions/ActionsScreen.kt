package org.avmedia.gshockGoogleSync.ui.actions

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import org.avmedia.gshockGoogleSync.ActionContainer
import org.avmedia.gshockGoogleSync.R
import org.avmedia.gshockGoogleSync.ui.common.LocalWatchFeatureManager
import org.avmedia.gshockGoogleSync.ui.common.PreviewContainer
import org.avmedia.gshockGoogleSync.ui.common.ScreenTitle
import org.avmedia.gshockGoogleSync.ui.common.ThemePreviews

@Composable
fun ActionsScreen(
    modifier: Modifier = Modifier,
    onOpenPluginSetup: (String) -> Unit = {},
    actionsViewModel: ActionsViewModel = androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel(),
    pluginRows: @Composable () -> Unit = { org.avmedia.gshockGoogleSync.plugins.PluginActionRows(onOpenPluginSetup) },
) {
    val watchFeatureManager = LocalWatchFeatureManager.current

    Surface(modifier = modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(modifier = Modifier.fillMaxSize()) {
            ScreenTitle(
                text = stringResource(id = R.string.actions),
                subtitle = stringResource(id = R.string.actions_subtitle),
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (watchFeatureManager.isFeatureSupported("actions.find_phone")) {
                    ToggleActionView(
                        ActionContainer.FindPhoneAction::class.java,
                        R.string.find_phone, R.drawable.find_phone, actionsViewModel
                    )
                }
                ToggleActionView(
                    ActionContainer.SetTimeAction::class.java,
                    R.string.set_time, R.drawable.ic_watch_later_black_24dp, actionsViewModel
                )
                if (watchFeatureManager.isFeatureSupported("actions.reminders")) {
                    ToggleActionView(
                        ActionContainer.SetEventsAction::class.java,
                        R.string.set_reminders, R.drawable.events, actionsViewModel
                    )
                }
                PhotoView(actionsViewModel)
                ToggleActionView(
                    ActionContainer.ToggleFlashlightAction::class.java,
                    R.string.toggle_flashlight, R.drawable.flashlight, actionsViewModel
                )
                ToggleActionView(
                    ActionContainer.StartVoiceAssistAction::class.java,
                    R.string.start_voice_assistant, R.drawable.voice_assist, actionsViewModel
                )
                ToggleActionView(
                    ActionContainer.NextTrack::class.java,
                    R.string.next_track, R.drawable.skip_next, actionsViewModel,
                    infoRes = R.string.skip_to_next_track_info
                )
                ToggleActionView(
                    ActionContainer.TogglePlayPauseAction::class.java,
                    R.string.play_pause, R.drawable.play_pause, actionsViewModel,
                    infoRes = R.string.play_pause_info
                )
                ToggleActionView(
                    ActionContainer.PrayerAlarmsAction::class.java,
                    R.string.set_prayer_alarms, R.drawable.prayer_times, actionsViewModel,
                    infoRes = R.string.prayer_times_info
                )
                pluginRows()
                SeparatorView()
                PhoneView(actionsViewModel)
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
internal fun ActionsContent(
    modifier: Modifier = Modifier,
    findPhoneEnabled: Boolean = false,
    setTimeEnabled: Boolean = true,
    setRemindersEnabled: Boolean = false,
    photoEnabled: Boolean = false,
    cameraOrientation: ActionContainer.CameraOrientation = ActionContainer.CameraOrientation.BACK,
    flashlightEnabled: Boolean = false,
    voiceAssistEnabled: Boolean = false,
    nextTrackEnabled: Boolean = false,
    playPauseEnabled: Boolean = false,
    prayerAlarmsEnabled: Boolean = false,
    phoneEnabled: Boolean = false,
    phoneNumber: String = "000-000-0000",
    pluginRows: @Composable () -> Unit = {},
) {
    val watchFeatureManager = LocalWatchFeatureManager.current

    Surface(modifier = modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(modifier = Modifier.fillMaxSize()) {
            ScreenTitle(
                text = stringResource(id = R.string.actions),
                subtitle = stringResource(id = R.string.actions_subtitle),
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (watchFeatureManager.isFeatureSupported("actions.find_phone")) {
                    ActionItem(
                        title = stringResource(id = R.string.find_phone),
                        resourceId = R.drawable.find_phone,
                        isEnabled = findPhoneEnabled,
                        onEnabledChange = {},
                    )
                }
                ActionItem(
                    title = stringResource(id = R.string.set_time),
                    resourceId = R.drawable.ic_watch_later_black_24dp,
                    isEnabled = setTimeEnabled,
                    onEnabledChange = {},
                )
                if (watchFeatureManager.isFeatureSupported("actions.reminders")) {
                    ActionItem(
                        title = stringResource(id = R.string.set_reminders),
                        resourceId = R.drawable.events,
                        isEnabled = setRemindersEnabled,
                        onEnabledChange = {},
                    )
                }
                PhotoViewContent(
                    isEnabled = photoEnabled,
                    cameraOrientation = cameraOrientation,
                    onEnabledChange = {},
                    onOrientationChange = {},
                )
                ActionItem(
                    title = stringResource(id = R.string.toggle_flashlight),
                    resourceId = R.drawable.flashlight,
                    isEnabled = flashlightEnabled,
                    onEnabledChange = {},
                )
                ActionItem(
                    title = stringResource(id = R.string.start_voice_assistant),
                    resourceId = R.drawable.voice_assist,
                    isEnabled = voiceAssistEnabled,
                    onEnabledChange = {},
                )
                ActionItem(
                    title = stringResource(id = R.string.next_track),
                    resourceId = R.drawable.skip_next,
                    infoText = stringResource(id = R.string.skip_to_next_track_info),
                    isEnabled = nextTrackEnabled,
                    onEnabledChange = {},
                )
                ActionItem(
                    title = stringResource(id = R.string.play_pause),
                    resourceId = R.drawable.play_pause,
                    infoText = stringResource(id = R.string.play_pause_info),
                    isEnabled = playPauseEnabled,
                    onEnabledChange = {},
                )
                ActionItem(
                    title = stringResource(id = R.string.set_prayer_alarms),
                    resourceId = R.drawable.prayer_times,
                    infoText = stringResource(id = R.string.prayer_times_info),
                    isEnabled = prayerAlarmsEnabled,
                    onEnabledChange = {},
                )
                pluginRows()
                SeparatorView()
                PhoneViewContent(
                    isEnabled = phoneEnabled,
                    phoneNumber = phoneNumber,
                    onEnabledChange = {},
                    onPhoneNumberChanged = {},
                )
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@ThemePreviews
@Composable
private fun ActionsScreenPreview() {
    PreviewContainer {
        ActionsContent(
            setTimeEnabled = true,
            photoEnabled = true,
            phoneEnabled = false,
        )
    }
}
