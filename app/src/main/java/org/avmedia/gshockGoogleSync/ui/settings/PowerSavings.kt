package org.avmedia.gshockGoogleSync.ui.settings

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import org.avmedia.gshockGoogleSync.R

@Composable
fun PowerSavings(
    powerSavingModeSetting: SettingsViewModel.PowerSavingMode,
    onUpdate: (SettingsViewModel.PowerSavingMode) -> Unit,
) {
    BasicSettings(
        title = stringResource(id = R.string.power_saving_mode),
        isSwitchOn = powerSavingModeSetting.powerSavingMode,
        featureId = "settings.power_saving",
        onSwitchToggle = { onUpdate(powerSavingModeSetting.copy(powerSavingMode = it)) }
    )
}
