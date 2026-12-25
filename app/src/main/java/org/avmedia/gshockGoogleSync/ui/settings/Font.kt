package org.avmedia.gshockGoogleSync.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import org.avmedia.gshockGoogleSync.R
import org.avmedia.gshockGoogleSync.ui.common.AppCard
import org.avmedia.gshockGoogleSync.ui.common.SegmentedOptionRow

@Composable
fun Font(
    onUpdate: (SettingsViewModel.Font) -> Unit,
    settingsViewModel: SettingsViewModel = hiltViewModel()
) {
    val state by settingsViewModel.state.collectAsState()
    val fontSetting =
        state.settingsMap[SettingsViewModel.Font::class.java] as? SettingsViewModel.Font ?: return
    FontContent(fontSetting = fontSetting, onUpdate = onUpdate)
}

@Composable
internal fun FontContent(
    fontSetting: SettingsViewModel.Font,
    onUpdate: (SettingsViewModel.Font) -> Unit,
) {

    AppCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = stringResource(id = R.string.font),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            SegmentedOptionRow(
                options = listOf("Standard", "Classic"),
                selectedIndex = if (fontSetting.font == SettingsViewModel.Font.FontType.STANDARD) 0 else 1,
                onOptionSelected = { index ->
                    onUpdate(
                        fontSetting.copy(
                            font = if (index == 0) {
                                SettingsViewModel.Font.FontType.STANDARD
                            } else {
                                SettingsViewModel.Font.FontType.CLASSIC
                            }
                        )
                    )
                },
            )
        }
    }
}
