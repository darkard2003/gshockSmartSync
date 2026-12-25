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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import org.avmedia.gshockGoogleSync.R
import org.avmedia.gshockGoogleSync.ui.common.AppSnackbar
import org.avmedia.gshockGoogleSync.ui.common.LocalWatchFeatureManager
import org.avmedia.gshockGoogleSync.ui.common.ScreenTitle
import timber.log.Timber

@Composable
fun ActionsRoute(
    modifier: Modifier = Modifier,
    actionsViewModel: ActionsViewModel = hiltViewModel(),
) {
    val state by actionsViewModel.uiState.collectAsState()

    LaunchedEffect(actionsViewModel) {
        actionsViewModel.uiEvents.collect { event ->
            when (event) {
                is ActionContainer.UiEvent.ShowSnackbar -> AppSnackbar(event.message)
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            Timber.i("Screen is now out of view. Saving state...")
            actionsViewModel.onIntent(ActionsIntent.Save)
        }
    }

    ActionsScreen(
        state = state,
        onIntent = actionsViewModel::onIntent,
        modifier = modifier,
    )
}

@Composable
fun ActionsScreen(
    state: ActionsUiState,
    onIntent: (ActionsIntent) -> Unit,
    modifier: Modifier = Modifier,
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
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (watchFeatureManager.isFeatureSupported("actions.find_phone")) {
                    PhoneFinderView(
                        isEnabled = state.findPhoneEnabled,
                        onToggle = { onIntent(ActionsIntent.ToggleAction(ActionContainer.FindPhoneAction::class.java, it)) },
                    )
                }
                SetTimeView(
                    isEnabled = state.setTimeEnabled,
                    onToggle = { onIntent(ActionsIntent.ToggleAction(ActionContainer.SetTimeAction::class.java, it)) },
                )
                if (watchFeatureManager.isFeatureSupported("actions.reminders")) {
                    RemindersView(
                        isEnabled = state.remindersEnabled,
                        onToggle = { onIntent(ActionsIntent.ToggleAction(ActionContainer.SetEventsAction::class.java, it)) },
                    )
                }
                PhotoView(
                    isEnabled = state.photoEnabled,
                    cameraOrientation = state.cameraOrientation,
                    onToggle = { onIntent(ActionsIntent.ToggleAction(ActionContainer.PhotoAction::class.java, it)) },
                    onOrientationChange = { onIntent(ActionsIntent.SetCameraOrientation(it)) },
                )
                FlashlightView(
                    isEnabled = state.flashlightEnabled,
                    onToggle = { onIntent(ActionsIntent.ToggleAction(ActionContainer.ToggleFlashlightAction::class.java, it)) },
                )
                VoiceAssistView(
                    isEnabled = state.voiceAssistEnabled,
                    onToggle = { onIntent(ActionsIntent.ToggleAction(ActionContainer.StartVoiceAssistAction::class.java, it)) },
                )
                SkipToNextTrackView(
                    isEnabled = state.skipToNextTrackEnabled,
                    onToggle = { onIntent(ActionsIntent.ToggleAction(ActionContainer.NextTrack::class.java, it)) },
                )
                PlayPauseView(
                    isEnabled = state.playPauseEnabled,
                    onToggle = { onIntent(ActionsIntent.ToggleAction(ActionContainer.TogglePlayPauseAction::class.java, it)) },
                )
                PrayerAlarmsView(
                    isEnabled = state.prayerAlarmsEnabled,
                    onToggle = { onIntent(ActionsIntent.ToggleAction(ActionContainer.PrayerAlarmsAction::class.java, it)) },
                )
                SeparatorView()
                PhoneView(
                    isEnabled = state.phoneDialEnabled,
                    phoneNumber = state.phoneNumber,
                    onToggle = { onIntent(ActionsIntent.ToggleAction(ActionContainer.PhoneDialAction::class.java, it)) },
                    onPhoneNumberChange = { onIntent(ActionsIntent.SetPhoneNumber(it)) },
                )
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun ActionsScreenPreview() {
    ActionsScreen(state = ActionsUiState(setTimeEnabled = true), onIntent = {})
}
