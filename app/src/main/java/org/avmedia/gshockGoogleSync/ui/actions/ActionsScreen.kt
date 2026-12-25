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
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.avmedia.gshockGoogleSync.ActionContainer
import org.avmedia.gshockGoogleSync.R
import org.avmedia.gshockGoogleSync.ui.common.LocalWatchFeatureManager
import org.avmedia.gshockGoogleSync.ui.common.ScreenTitle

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
                subtitle = "Short-press lower-right watch button",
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

@Preview(showBackground = true)
@Composable
private fun ActionsScreenPreview() {
    ActionsScreen()
}
