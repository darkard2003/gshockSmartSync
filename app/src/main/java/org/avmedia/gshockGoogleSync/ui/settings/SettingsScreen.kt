package org.avmedia.gshockGoogleSync.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Watch
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import org.avmedia.gshockGoogleSync.R
import org.avmedia.gshockGoogleSync.core.ui.UiEffect
import org.avmedia.gshockGoogleSync.ui.common.AppButtonStyle
import org.avmedia.gshockGoogleSync.ui.common.AppSnackbar
import org.avmedia.gshockGoogleSync.ui.common.BusyLockContainer
import org.avmedia.gshockGoogleSync.ui.common.ButtonData
import org.avmedia.gshockGoogleSync.ui.common.ButtonsRow
import org.avmedia.gshockGoogleSync.ui.common.InfoButton
import org.avmedia.gshockGoogleSync.ui.common.ScreenTitle
import org.avmedia.gshockGoogleSync.ui.common.SyncProgressBar
import org.avmedia.gshockGoogleSync.ui.common.WatchFeature

@Composable
fun SettingsRoute(settingsViewModel: SettingsViewModel = hiltViewModel()) {
    val state by settingsViewModel.uiState.collectAsState()

    LaunchedEffect(settingsViewModel) {
        settingsViewModel.effects.collect { effect ->
            when (effect) {
                is UiEffect.ShowSnackbar -> AppSnackbar(effect.message)
            }
        }
    }

    SettingsScreen(
        state = state,
        onIntent = settingsViewModel::onIntent,
    )
}

@Composable
fun SettingsScreen(
    state: SettingsUiState,
    onIntent: (SettingsIntent) -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            ScreenTitle(
                text = stringResource(id = R.string.settings),
                subtitle = when {
                    state.isSending -> "Sending settings to watch…"
                    state.isAutoFilling -> "Applying recommended settings…"
                    state.isLoading -> "Syncing settings from watch…"
                    else -> null
                },
            )
            SyncProgressBar(visible = state.isBusy)

            BusyLockContainer(
                locked = state.isBusy,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    SettingsList(state = state, onIntent = onIntent)
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }

            BottomRow(
                onAutoFill = { onIntent(SettingsIntent.ApplySmartDefaults) },
                onSendToWatch = { onIntent(SettingsIntent.SendToWatch) },
                isLoading = state.isLoading,
                isAutoFilling = state.isAutoFilling,
                isSending = state.isSending,
            )
        }
    }
}

@Composable
fun SettingsList(
    state: SettingsUiState,
    onIntent: (SettingsIntent) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        WatchFeature(id = "locale_card") {
            Locale(
                localeSetting = state.locale,
                onUpdate = { onIntent(SettingsIntent.UpdateLocale(it)) },
            )
        }
        WatchFeature(id = "operation_tone_card") {
            OperationalTone(
                operationToneSetting = state.operationSound,
                onUpdate = { onIntent(SettingsIntent.UpdateOperationSound(it)) },
            )
        }
        WatchFeature(id = "light_card") {
            Light(
                lightSetting = state.light,
                onUpdate = { onIntent(SettingsIntent.UpdateLight(it)) },
            )
        }
        WatchFeature(id = "power_saving_card") {
            state.powerSavingMode?.let { powerSaving ->
                PowerSavings(
                    powerSavingModeSetting = powerSaving,
                    onUpdate = { onIntent(SettingsIntent.UpdatePowerSavingMode(it)) },
                )
            }
        }
        WatchFeature(id = "font_card") {
            state.font?.let { font ->
                Font(
                    fontSetting = font,
                    onUpdate = { onIntent(SettingsIntent.UpdateFont(it)) },
                )
            }
        }
        WatchFeature(id = "time_adjustment_card") {
            TimeAdjustment(
                timeAdjustmentSetting = state.timeAdjustment,
                onUpdate = { onIntent(SettingsIntent.UpdateTimeAdjustment(it)) },
            )
        }
    }
}

@Composable
fun BottomRow(
    onAutoFill: () -> Unit,
    onSendToWatch: () -> Unit,
    modifier: Modifier = Modifier,
    isLoading: Boolean = false,
    isAutoFilling: Boolean = false,
    isSending: Boolean = false,
) {
    ButtonsRow(
        modifier = modifier,
        leadingContent = {
            InfoButton(infoText = stringResource(id = R.string.auto_fill_help))
        },
        buttons = listOf(
            ButtonData(
                text = "Auto-Fill",
                onClick = onAutoFill,
                style = AppButtonStyle.Tonal,
                icon = Icons.Rounded.AutoFixHigh,
                enabled = !isLoading && !isSending,
                isLoading = isAutoFilling,
            ),
            ButtonData(
                text = stringResource(id = R.string.send_to_watch),
                onClick = onSendToWatch,
                style = AppButtonStyle.Primary,
                icon = Icons.Rounded.Watch,
                enabled = !isLoading && !isAutoFilling,
                isLoading = isSending,
            ),
        ),
    )
}

@Preview(showBackground = true)
@Composable
fun PreviewSettingsScreen() {
    SettingsScreen(state = SettingsUiState(), onIntent = {})
}
