package org.avmedia.gshockGoogleSync.ui.settings

import AppText
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import org.avmedia.gshockGoogleSync.R
import org.avmedia.gshockGoogleSync.ui.common.AppCard
import org.avmedia.gshockGoogleSync.ui.common.LocalWatchFeatureManager
import org.avmedia.gshockGoogleSync.ui.common.PreviewContainer
import org.avmedia.gshockGoogleSync.ui.common.SegmentedOptionRow
import org.avmedia.gshockGoogleSync.ui.common.ThemePreviews
import org.avmedia.gshockGoogleSync.ui.common.WatchFeature

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Locale(
    onUpdate: (SettingsViewModel.Locale) -> Unit,
    settingsViewModel: SettingsViewModel = hiltViewModel()
) {
    val state by settingsViewModel.state.collectAsState()
    val localeSetting =
        state.settingsMap[SettingsViewModel.Locale::class.java] as? SettingsViewModel.Locale ?: return
    LocaleContent(localeSetting = localeSetting, onUpdate = onUpdate)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LocaleContent(
    localeSetting: SettingsViewModel.Locale,
    onUpdate: (SettingsViewModel.Locale) -> Unit,
) {

    val watchFeatureManager = LocalWatchFeatureManager.current
    val hasTimeFormat = watchFeatureManager.isFeatureSupported("locale.time_format")
    val hasDateFormat = watchFeatureManager.isFeatureSupported("locale.date_format")
    val hasWeekLanguage = watchFeatureManager.isFeatureSupported("locale.week_language")

    AppCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.fillMaxWidth()) {
            WatchFeature(id = "locale.time_format") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = stringResource(id = R.string.time_format),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    SegmentedOptionRow(
                        options = listOf(
                            stringResource(id = R.string._12h),
                            stringResource(id = R.string._24h),
                        ),
                        selectedIndex = if (localeSetting.timeFormat == SettingsViewModel.Locale.TimeFormat.TWELVE_HOURS) 0 else 1,
                        onOptionSelected = { index ->
                            onUpdate(
                                localeSetting.copy(
                                    timeFormat = if (index == 0) {
                                        SettingsViewModel.Locale.TimeFormat.TWELVE_HOURS
                                    } else {
                                        SettingsViewModel.Locale.TimeFormat.TWENTY_FOUR_HOURS
                                    }
                                )
                            )
                        },
                    )
                }
            }

            if (hasTimeFormat && (hasDateFormat || hasWeekLanguage)) {
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                )
            }

            WatchFeature(id = "locale.date_format") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = stringResource(id = R.string.date_format),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    SegmentedOptionRow(
                        options = listOf(
                            stringResource(id = R.string.mm_dd),
                            stringResource(id = R.string.dd_mm),
                        ),
                        selectedIndex = if (localeSetting.dateFormat == SettingsViewModel.Locale.DateFormat.MONTH_DAY) 0 else 1,
                        onOptionSelected = { index ->
                            onUpdate(
                                localeSetting.copy(
                                    dateFormat = if (index == 0) {
                                        SettingsViewModel.Locale.DateFormat.MONTH_DAY
                                    } else {
                                        SettingsViewModel.Locale.DateFormat.DAY_MONTH
                                    }
                                )
                            )
                        },
                    )
                }
            }

            if (hasDateFormat && hasWeekLanguage) {
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                )
            }

            WatchFeature(id = "locale.week_language") {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                ) {
                    Text(
                        text = stringResource(id = R.string.language),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(0.9f),
                    )

                    LanguageDropdownMenu(
                        modifier = Modifier.weight(1.4f),
                        onUpdate = onUpdate,
                        localeSetting = localeSetting,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LanguageDropdownMenu(
    onUpdate: (SettingsViewModel.Locale) -> Unit,
    localeSetting: SettingsViewModel.Locale,
    modifier: Modifier = Modifier,
) {
    val languages = SettingsViewModel.Locale.DayOfWeekLanguage.entries
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        modifier = modifier,
        expanded = expanded,
        onExpandedChange = { expanded = !expanded },
    ) {
        OutlinedTextField(
            value = localeSetting.dayOfWeekLanguage.nativeName,
            onValueChange = {},
            readOnly = true,
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            label = {
                AppText(text = stringResource(R.string.select_language))
            },
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(
                    ExposedDropdownMenuAnchorType.PrimaryNotEditable,
                    true,
                ),
            trailingIcon = {
                ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded)
            },
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            languages.forEach { language ->
                DropdownMenuItem(
                    text = { AppText(language.nativeName) },
                    onClick = {
                        expanded = false
                        onUpdate(localeSetting.copy(dayOfWeekLanguage = language))
                    },
                )
            }
        }
    }
}

@ThemePreviews
@Composable
fun PreviewLocale() {
    PreviewContainer {
        LocaleContent(
            localeSetting = SettingsViewModel.Locale(),
            onUpdate = {},
        )
    }
}
