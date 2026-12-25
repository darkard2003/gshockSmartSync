package org.avmedia.gshockGoogleSync.ui.actions

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import javax.inject.Inject

private const val DEFAULT_PHONE_PLACEHOLDER = "000-000-0000"

@Immutable
data class ActionsUiState(
    val findPhoneEnabled: Boolean = false,
    val setTimeEnabled: Boolean = false,
    val remindersEnabled: Boolean = false,
    val photoEnabled: Boolean = false,
    val cameraOrientation: ActionContainer.CameraOrientation = ActionContainer.CameraOrientation.BACK,
    val flashlightEnabled: Boolean = false,
    val voiceAssistEnabled: Boolean = false,
    val skipToNextTrackEnabled: Boolean = false,
    val playPauseEnabled: Boolean = false,
    val prayerAlarmsEnabled: Boolean = false,
    val phoneDialEnabled: Boolean = false,
    val phoneNumber: String = DEFAULT_PHONE_PLACEHOLDER,
)

sealed interface ActionsIntent {
    data class ToggleAction(
        val actionClass: Class<out ActionContainer.Action>,
        val enabled: Boolean,
    ) : ActionsIntent

    data class SetCameraOrientation(
        val orientation: ActionContainer.CameraOrientation,
    ) : ActionsIntent

    data class SetPhoneNumber(val phoneNumber: String) : ActionsIntent
    data object Save : ActionsIntent
}

/**
 * Screen-scoped MVI/UDF facade over the process-scoped [ActionContainer] singleton.
 *
 * Maintains an immutable [ActionsUiState] snapshot so Compose recomposes reliably
 * even though [ActionContainer] mutates action instances in place for background
 * watch-button execution.
 */
@HiltViewModel
class ActionsViewModel @Inject constructor(
    private val container: ActionContainer,
) : ViewModel() {

    private val _uiState = MutableStateFlow(snapshotFromContainer())
    val uiState: StateFlow<ActionsUiState> = _uiState.asStateFlow()

    val actions: StateFlow<List<ActionContainer.Action>> = container.actions
    val uiEvents: SharedFlow<ActionContainer.UiEvent> = container.uiEvents

    init {
        container.actions
            .onEach { _uiState.value = snapshotFromContainer() }
            .launchIn(viewModelScope)
    }

    fun onIntent(intent: ActionsIntent) {
        when (intent) {
            is ActionsIntent.ToggleAction -> {
                val action = container.getAction(intent.actionClass)
                action.enabled = intent.enabled
                container.updateAction(action)
                _uiState.value = snapshotFromContainer()
            }

            is ActionsIntent.SetCameraOrientation -> {
                val photoAction = container.getAction(ActionContainer.PhotoAction::class.java)
                photoAction.cameraOrientation = intent.orientation
                container.updateAction(photoAction)
                _uiState.value = snapshotFromContainer()
            }

            is ActionsIntent.SetPhoneNumber -> {
                val phoneAction = container.getAction(ActionContainer.PhoneDialAction::class.java)
                phoneAction.phoneNumber = intent.phoneNumber.ifBlank { DEFAULT_PHONE_PLACEHOLDER }
                container.updateAction(phoneAction)
                _uiState.value = snapshotFromContainer()
            }

            ActionsIntent.Save -> container.onCleared()
        }
    }

    fun <T : ActionContainer.Action> getAction(type: Class<T>): T = container.getAction(type)

    fun <T : ActionContainer.Action> updateAction(updatedAction: T) {
        container.updateAction(updatedAction)
        _uiState.value = snapshotFromContainer()
    }

    fun save() = container.onCleared()

    override fun onCleared() = container.onCleared()

    private fun snapshotFromContainer(): ActionsUiState {
        val current = container.actions.value
        val photo = current.filterIsInstance<ActionContainer.PhotoAction>().firstOrNull()
        val phone = current.filterIsInstance<ActionContainer.PhoneDialAction>().firstOrNull()

        return ActionsUiState(
            findPhoneEnabled = current.filterIsInstance<ActionContainer.FindPhoneAction>().firstOrNull()?.enabled ?: false,
            setTimeEnabled = current.filterIsInstance<ActionContainer.SetTimeAction>().firstOrNull()?.enabled ?: false,
            remindersEnabled = current.filterIsInstance<ActionContainer.SetEventsAction>().firstOrNull()?.enabled ?: false,
            photoEnabled = photo?.enabled ?: false,
            cameraOrientation = photo?.cameraOrientation ?: ActionContainer.CameraOrientation.BACK,
            flashlightEnabled = current.filterIsInstance<ActionContainer.ToggleFlashlightAction>().firstOrNull()?.enabled ?: false,
            voiceAssistEnabled = current.filterIsInstance<ActionContainer.StartVoiceAssistAction>().firstOrNull()?.enabled ?: false,
            skipToNextTrackEnabled = current.filterIsInstance<ActionContainer.NextTrack>().firstOrNull()?.enabled ?: false,
            playPauseEnabled = current.filterIsInstance<ActionContainer.TogglePlayPauseAction>().firstOrNull()?.enabled ?: false,
            prayerAlarmsEnabled = current.filterIsInstance<ActionContainer.PrayerAlarmsAction>().firstOrNull()?.enabled ?: false,
            phoneDialEnabled = phone?.enabled ?: false,
            phoneNumber = phone?.phoneNumber?.takeIf { it.isNotBlank() }?.trim() ?: DEFAULT_PHONE_PLACEHOLDER,
        )
    }
}
