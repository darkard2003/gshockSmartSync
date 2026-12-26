package org.avmedia.gshockGoogleSync.ui.settings

import AppSwitch
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import org.avmedia.gshockGoogleSync.R
import org.avmedia.gshockGoogleSync.ui.common.AppCard
import org.avmedia.gshockGoogleSync.ui.common.LocalWatchFeatureManager
import org.avmedia.gshockGoogleSync.ui.common.SegmentedOptionRow
import org.avmedia.gshockGoogleSync.ui.common.WatchFeature

@Composable
fun Light(
    onUpdate: (SettingsViewModel.Light) -> Unit,
    settingsViewModel: SettingsViewModel = hiltViewModel()
) {
    val state by settingsViewModel.state.collectAsState()
    val lightSetting =
        state.settingsMap[SettingsViewModel.Light::class.java] as? SettingsViewModel.Light ?: return
    LightContent(lightSetting = lightSetting, onUpdate = onUpdate)
}

@Composable
internal fun LightContent(
    lightSetting: SettingsViewModel.Light,
    onUpdate: (SettingsViewModel.Light) -> Unit,
) {
    val watchFeatureManager = LocalWatchFeatureManager.current

    AppCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.fillMaxWidth()) {
            WatchFeature(id = "light.auto_light") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = stringResource(id = R.string.auto_light),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    AppSwitch(
                        checked = lightSetting.autoLight,
                        onCheckedChange = { onUpdate(lightSetting.copy(autoLight = it)) },
                    )
                }

                if (watchFeatureManager.isFeatureSupported("light.duration")) {
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                    )
                }
            }

            WatchFeature(id = "light.duration") {
                val shortLabel = watchFeatureManager.getString("light.short_duration") as String
                val longLabel = watchFeatureManager.getString("light.long_duration") as String

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = stringResource(id = R.string.illumination_period),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    SegmentedOptionRow(
                        options = listOf(shortLabel, longLabel),
                        selectedIndex = if (lightSetting.duration == SettingsViewModel.Light.LightDuration.TWO_SECONDS) 0 else 1,
                        onOptionSelected = { index ->
                            onUpdate(
                                lightSetting.copy(
                                    duration = if (index == 0) {
                                        SettingsViewModel.Light.LightDuration.TWO_SECONDS
                                    } else {
                                        SettingsViewModel.Light.LightDuration.FOUR_SECONDS
                                    }
                                )
                            )
                        },
                    )
                }
            }
        }
    }
}
