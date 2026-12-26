package org.avmedia.gshockGoogleSync.ui.settings

import android.annotation.SuppressLint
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import org.avmedia.gshockGoogleSync.R
import org.avmedia.gshockGoogleSync.h5600.H5600Feature
import org.avmedia.gshockGoogleSync.theme.GShockSmartSyncTheme
import org.avmedia.gshockGoogleSync.ui.common.AppButtonStyle
import org.avmedia.gshockGoogleSync.ui.common.BusyLockContainer
import org.avmedia.gshockGoogleSync.ui.common.ButtonData
import org.avmedia.gshockGoogleSync.ui.common.ButtonsRow
import org.avmedia.gshockGoogleSync.ui.common.InfoButton
import org.avmedia.gshockGoogleSync.ui.common.LocalWatchFeatureManager
import org.avmedia.gshockGoogleSync.ui.common.PreviewContainer
import org.avmedia.gshockGoogleSync.ui.common.ScreenTitle
import org.avmedia.gshockGoogleSync.ui.common.SyncProgressBar
import org.avmedia.gshockGoogleSync.ui.common.ThemePreviews
import org.avmedia.gshockGoogleSync.ui.common.WatchFeature
import org.avmedia.gshockGoogleSync.ui.watchhealth.WatchHealthLinks
import org.avmedia.gshockGoogleSync.utils.Utils
import org.avmedia.gshockGoogleSync.watch.WatchInfoH5600Features

@SuppressLint("MutableCollectionMutableState")
@Composable
fun SettingsScreen(
    onOpenPlugins: () -> Unit = {},
    onOpenAbout: () -> Unit = {},
    onOpenWatchFace: () -> Unit = {},
    onOpenWatchHealth: () -> Unit = {},
    onOpenNotifications: () -> Unit = {},
    onOpenWorkouts: () -> Unit = {},
    onOpenTide: () -> Unit = {},
) {
    val settingsViewModel: SettingsViewModel = hiltViewModel()
    val isModified by settingsViewModel.isModified.collectAsState()
    val isLoading by settingsViewModel.isLoading.collectAsState()
    val isAutoFilling by settingsViewModel.isAutoFilling.collectAsState()
    val isSending by settingsViewModel.isSending.collectAsState()

    GShockSmartSyncTheme {
        SettingsScaffold(
            isModified = isModified,
            isLoading = isLoading,
            isAutoFilling = isAutoFilling,
            isSending = isSending,
            onAutoFill = settingsViewModel::setSmartDefaults,
            onSendToWatch = settingsViewModel::sendToWatch,
            listContent = {
                SettingsList(
                    onOpenWatchFace = onOpenWatchFace,
                    onOpenWatchHealth = onOpenWatchHealth,
                    onOpenNotifications = onOpenNotifications,
                    onOpenWorkouts = onOpenWorkouts,
                    onOpenTide = onOpenTide,
                )
            },
            bottomLinksSlot = {
                // Last: one Plugins row (its own screen lists them), then About.
                SettingsBottomLinks(onOpenPlugins = onOpenPlugins, onOpenAbout = onOpenAbout)
            },
        )
    }
}

@Composable
private fun SettingsScaffold(
    isModified: Boolean,
    isLoading: Boolean,
    isAutoFilling: Boolean,
    isSending: Boolean,
    onAutoFill: () -> Unit,
    onSendToWatch: () -> Unit,
    listContent: @Composable () -> Unit,
    bottomLinksSlot: @Composable () -> Unit,
) {
    val isBusy = isLoading || isAutoFilling || isSending
    val statusSubtitle = when {
        isSending -> stringResource(id = R.string.sending_settings_to_watch)
        isAutoFilling -> stringResource(id = R.string.applying_recommended_settings)
        isLoading -> stringResource(id = R.string.syncing_settings_from_watch)
        else -> null
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            ScreenTitle(
                text = stringResource(id = R.string.settings),
                subtitle = statusSubtitle,
            )
            SyncProgressBar(visible = isBusy)
            BusyLockContainer(
                locked = isBusy,
                modifier = Modifier.weight(1f),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    listContent()
                    bottomLinksSlot()
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
            SettingsBottomRowContent(
                isModified = isModified,
                isLoading = isLoading,
                isAutoFilling = isAutoFilling,
                isSending = isSending,
                onAutoFill = onAutoFill,
                onSendToWatch = onSendToWatch,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
internal fun SettingsContent(
    localeSetting: SettingsViewModel.Locale = SettingsViewModel.Locale(),
    operationSoundSetting: SettingsViewModel.OperationSound = SettingsViewModel.OperationSound(),
    lightSetting: SettingsViewModel.Light = SettingsViewModel.Light(),
    powerSavingMode: Boolean = true,
    fontSetting: SettingsViewModel.Font = SettingsViewModel.Font(),
    timeAdjustment: Boolean = true,
    adjustmentTimeMinutes: Int = 30,
    fineAdjustment: Int = 0,
    notifyMe: Boolean = true,
    isModified: Boolean = false,
    isLoading: Boolean = false,
    isAutoFilling: Boolean = false,
    isSending: Boolean = false,
    onAutoFill: () -> Unit = {},
    onSendToWatch: () -> Unit = {},
    watchHealthLinksSlot: @Composable () -> Unit = {},
    phoneNotificationsSlot: @Composable () -> Unit = {},
    bottomLinksSlot: @Composable () -> Unit = { SettingsBottomRows("0 on", {}, {}) },
) {
    SettingsScaffold(
        isModified = isModified,
        isLoading = isLoading,
        isAutoFilling = isAutoFilling,
        isSending = isSending,
        onAutoFill = onAutoFill,
        onSendToWatch = onSendToWatch,
        listContent = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                watchHealthLinksSlot()
                WatchFeature(id = "locale_card") {
                    LocaleContent(localeSetting = localeSetting, onUpdate = {})
                }
                WatchFeature(id = "operation_tone_card") {
                    OperationalToneContent(operationToneSetting = operationSoundSetting, onUpdate = {})
                }
                WatchFeature(id = "light_card") {
                    LightContent(lightSetting = lightSetting, onUpdate = {})
                }
                WatchFeature(id = "power_saving_card") {
                    PowerSavingsContent(powerSavingMode = powerSavingMode, onUpdate = {})
                }
                WatchFeature(id = "font_card") {
                    FontContent(fontSetting = fontSetting, onUpdate = {})
                }
                WatchFeature(id = "time_adjustment_card") {
                    TimeAdjustmentContent(
                        timeAdjustment = timeAdjustment,
                        adjustmentTimeMinutes = adjustmentTimeMinutes,
                        fineAdjustment = fineAdjustment,
                        notifyMe = notifyMe,
                        onTimeAdjustmentChange = {},
                        onAdjustmentMinutesChange = {},
                        onFineAdjustmentChange = {},
                        onNotifyMeChange = {},
                    )
                }
                phoneNotificationsSlot()
            }
        },
        bottomLinksSlot = bottomLinksSlot,
    )
}

@Composable
fun SettingsList(
    onOpenWatchFace: () -> Unit = {},
    onOpenWatchHealth: () -> Unit = {},
    onOpenNotifications: () -> Unit = {},
    onOpenWorkouts: () -> Unit = {},
    onOpenTide: () -> Unit = {},
) {
    val settingsViewModel: SettingsViewModel = hiltViewModel()

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // The watch face and the health settings of the DW-H5600 family open from the top of Settings.
        WatchInfoH5600Features.registry.let { h5600 ->
            WatchHealthLinks(
                onOpenWatchFace, onOpenWatchHealth, onOpenNotifications, onOpenWorkouts, onOpenTide,
                showWatchFace = h5600.isAvailable(H5600Feature.WATCH_FACE),
                showTide = h5600.isAvailable(H5600Feature.TIDE),
                showWatchHealth = h5600.isAvailable(H5600Feature.WATCH_HEALTH_SETTINGS),
                showNotifications = h5600.isAvailable(H5600Feature.NOTIFICATION_SETTINGS),
                showWorkouts = h5600.isAvailable(H5600Feature.WORKOUT_SETTINGS),
            )
        }
        WatchFeature(id = "locale_card") {
            Locale(settingsViewModel::onSettingUpdated)
        }
        WatchFeature(id = "operation_tone_card") {
            OperationalTone(settingsViewModel::onSettingUpdated)
        }
        WatchFeature(id = "light_card") {
            Light(settingsViewModel::onSettingUpdated)
        }
        WatchFeature(id = "power_saving_card") {
            PowerSavings(settingsViewModel::onSettingUpdated)
        }
        WatchFeature(id = "font_card") {
            Font(settingsViewModel::onSettingUpdated)
        }
        WatchFeature(id = "time_adjustment_card") {
            TimeAdjustment(settingsViewModel::onSettingUpdated)
        }
        PhoneNotificationsCard()
    }
}

@Composable
fun BottomRow(modifier: Modifier, settingsViewModel: SettingsViewModel = hiltViewModel()) {
    val isModified by settingsViewModel.isModified.collectAsState()
    val isLoading by settingsViewModel.isLoading.collectAsState()
    val isAutoFilling by settingsViewModel.isAutoFilling.collectAsState()
    val isSending by settingsViewModel.isSending.collectAsState()
    SettingsBottomRowContent(
        isModified = isModified,
        isLoading = isLoading,
        isAutoFilling = isAutoFilling,
        isSending = isSending,
        onAutoFill = settingsViewModel::setSmartDefaults,
        onSendToWatch = settingsViewModel::sendToWatch,
        modifier = modifier,
    )
}

@Composable
private fun SettingsBottomRowContent(
    isModified: Boolean,
    isLoading: Boolean,
    isAutoFilling: Boolean,
    isSending: Boolean,
    onAutoFill: () -> Unit,
    onSendToWatch: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // AUTO fills in basic watch settings (language, formats, light...), so it is only offered
    // on watches that have them.
    val hasWatchSettings = LocalWatchFeatureManager.current.isFeatureSupported("settings.watch_settings")

    val autoButton = ButtonData(
        text = Utils.shortenStringNewLine(
            stringResource(id = R.string.auto_configure_settings),
            15,
            "AUTO"
        ),
        onClick = onAutoFill,
        enabled = !isLoading && !isSending,
        isLoading = isAutoFilling,
        style = AppButtonStyle.Tonal,
    )
    val sendButton = ButtonData(
        text = stringResource(id = R.string.send_to_watch),
        onClick = onSendToWatch,
        enabled = isModified && !isLoading && !isAutoFilling,
        isLoading = isSending,
        style = AppButtonStyle.Primary,
    )
    val buttons = if (hasWatchSettings) listOf(autoButton, sendButton) else listOf(sendButton)

    ButtonsRow(
        buttons = buttons,
        modifier = modifier,
        leadingContent = if (hasWatchSettings) {
            { InfoButton(infoText = stringResource(id = R.string.auto_fill_help)) }
        } else {
            null
        },
    )
}

@ThemePreviews
@Composable
fun PreviewSettingsScreen() {
    PreviewContainer {
        SettingsContent(
            localeSetting = SettingsViewModel.Locale(
                dateFormat = SettingsViewModel.Locale.DateFormat.DAY_MONTH,
            ),
            operationSoundSetting = SettingsViewModel.OperationSound(sound = true),
            lightSetting = SettingsViewModel.Light(
                duration = SettingsViewModel.Light.LightDuration.FOUR_SECONDS,
            ),
            powerSavingMode = true,
            isModified = false,
        )
    }
}
