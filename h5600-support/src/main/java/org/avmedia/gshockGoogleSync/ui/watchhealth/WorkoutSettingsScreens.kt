package org.avmedia.gshockGoogleSync.ui.watchhealth

import AppSwitch
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import org.avmedia.gshockGoogleSync.ui.common.AppCardGroup
import org.avmedia.gshockGoogleSync.ui.common.AppSubScreen
import org.avmedia.gshockGoogleSync.ui.common.ButtonData
import org.avmedia.gshockGoogleSync.ui.common.ButtonsRow
import org.avmedia.gshockGoogleSync.ui.common.CardGroupDivider
import org.avmedia.gshockGoogleSync.ui.common.SectionHeader
import org.avmedia.gshockGoogleSync.ui.common.SubScreenPreviewWrapper
import org.avmedia.gshockGoogleSync.ui.common.ThemePreviews
import org.avmedia.gshockapi.io.ActivityFaceCodec
import org.avmedia.gshockapi.io.ActivityListCodec
import org.avmedia.gshockapi.io.ActivityModels
import org.avmedia.gshockapi.io.HeartRateSettingCodec
import org.avmedia.gshockapi.io.TrainingAlertCodec

/** The Activity settings list: which activities the watch shows and in what order, then one row per activity. */
@Composable
fun WorkoutSettingsListScreen(
    onBack: () -> Unit,
    onOpen: (Int) -> Unit,
    viewModel: WorkoutSettingsListViewModel = hiltViewModel(),
) {
    val ui by viewModel.ui.collectAsState()
    WorkoutSettingsListContent(ui, onBack, viewModel::refresh, onOpen, viewModel::setEnabled, viewModel::move)
}

@Composable
fun WorkoutSettingsListContent(
    ui: WorkoutListUi,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onOpen: (Int) -> Unit,
    onEnable: (Int, Boolean) -> Unit = { _, _ -> },
    onMove: (Int, Int) -> Unit = { _, _ -> },
) {
    val family = ActivityModels.H5600
    AppSubScreen(title = "Activity settings", onBack = onBack) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            val all = ui.activities
            if (all != null) {
                val on = ActivityModels.visible(family, all)
                val off = ActivityModels.offered(family).filter { it !in on }
                Section("Activities on the watch")
                AppCardGroup {
                    on.forEachIndexed { i, code ->
                        if (i > 0) CardGroupDivider()
                        ActivityOnRowContent(code, i + 1, i > 0, i < on.size - 1, !ui.working, onEnable, onMove)
                    }
                    off.forEachIndexed { i, code ->
                        if (on.isNotEmpty() || i > 0) CardGroupDivider()
                        ActivityOnRowContent(code, null, false, false, !ui.working, onEnable, onMove)
                    }
                }
                if (on.isNotEmpty()) {
                    Section("Settings of one activity")
                    AppCardGroup {
                        on.forEachIndexed { i, code ->
                            if (i > 0) CardGroupDivider()
                            ValueRowContent(ActivityModels.name(family, code), ">", !ui.working) { onOpen(code) }
                        }
                    }
                }
            }
            val text = if (ui.working) "Talking to the watch..." else ui.message
            if (text != null) {
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
                )
            }
        }
        ButtonsRow(buttons = listOf(ButtonData("Read again", onRefresh, enabled = !ui.working)))
    }
}

private const val NO_ANSWER = "Not answered"

private fun onOff(on: Boolean) = if (on) "On" else "Off"

/** The settings of one activity. */
@Composable
fun WorkoutActivityScreen(
    activity: Int,
    onBack: () -> Unit,
    viewModel: WorkoutActivityViewModel = hiltViewModel(),
) {
    LaunchedEffect(activity) { viewModel.load(activity) }
    val ui by viewModel.ui.collectAsState()
    WorkoutActivityContent(ui, onBack, viewModel)
}

@Composable
fun WorkoutActivityContent(
    ui: WorkoutActivityUi,
    onBack: () -> Unit,
    viewModel: WorkoutActivityViewModel,
) = WorkoutActivityContent(
    ui = ui,
    onBack = onBack,
    onAutoPause = viewModel::setAutoPause,
    onAutoRunDetection = viewModel::setAutoRunDetection,
    onPhoneLocation = viewModel::setPhoneLocation,
    onInZoneNotice = viewModel::setInZoneNotice,
    onUseTarget = viewModel::setUseTarget,
    onZoneAlert = viewModel::setZoneAlert,
    onHeartRateMode = viewModel::setHeartRateMode,
    onDistanceRepeat = viewModel::setDistanceRepeat,
    onCaloriesRepeat = viewModel::setCaloriesRepeat,
    onAltitudeRepeat = viewModel::setAltitudeRepeat,
    onRefresh = viewModel::refresh,
)

@Composable
internal fun WorkoutActivityContent(
    ui: WorkoutActivityUi,
    onBack: () -> Unit,
    onAutoPause: (Boolean) -> Unit,
    onAutoRunDetection: (Boolean) -> Unit,
    onPhoneLocation: (Boolean) -> Unit,
    onInZoneNotice: (Boolean) -> Unit,
    onUseTarget: (Boolean) -> Unit,
    onZoneAlert: (Boolean) -> Unit,
    onHeartRateMode: (Int) -> Unit,
    onDistanceRepeat: (Int) -> Unit,
    onCaloriesRepeat: (Int) -> Unit,
    onAltitudeRepeat: (Int) -> Unit,
    onRefresh: () -> Unit,
) {
    var picker by remember { mutableStateOf<String?>(null) }
    val can = !ui.working
    AppSubScreen(title = ActivityModels.name(ActivityModels.H5600, ui.activity), onBack = onBack) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Section("Auto lap and pause")
            val run = ui.run
            AppCardGroup {
                SwitchRowContent("Auto pause", run?.autoPause ?: false, can && run != null, onChange = onAutoPause)
                CardGroupDivider()
                SwitchRowContent("Auto run detection", run?.trainingAlerts ?: false, can && run != null, onChange = onAutoRunDetection)
                CardGroupDivider()
                SwitchRowContent("Use the phone's location", run?.phoneLocation ?: false, can && run != null, onChange = onPhoneLocation)
            }
            Section("Heart rate")
            val hr = ui.heartRate
            val flags = ui.heartRateFlags
            AppCardGroup {
                ValueRowContent("Measurement", hr?.let { HEART_RATE_MODES[it.mode] } ?: NO_ANSWER, can && hr != null) { picker = "hr" }
                CardGroupDivider()
                SwitchRowContent("In-zone notice", flags?.inZoneNotice ?: false, can && flags != null, onChange = onInZoneNotice)
                CardGroupDivider()
                SwitchRowContent("Use target", flags?.useTarget ?: false, can && flags != null, onChange = onUseTarget)
                CardGroupDivider()
                SwitchRowContent("Zone alert", flags?.zoneAlert ?: false, can && flags != null, onChange = onZoneAlert)
                CardGroupDivider()
                ValueRowContent("Target zone and limits", hr?.let { "Zone ${it.zone}, ${it.lowBpm} to ${it.highBpm} bpm" } ?: NO_ANSWER, false, note = "Read only")
            }
            Section("Training alerts")

            val alerts = ui.alerts
            AppCardGroup {
                ValueRowContent("Distance alert", alerts?.let { repeatText(it.distanceRepeat) } ?: NO_ANSWER, can && alerts != null) { picker = "distance" }
                CardGroupDivider()
                ValueRowContent("Calories alert", alerts?.let { repeatText(it.caloriesRepeat) } ?: NO_ANSWER, can && alerts != null) { picker = "calories" }
                CardGroupDivider()
                ValueRowContent("Altitude alert", alerts?.let { repeatText(it.altitudeRepeat) } ?: NO_ANSWER, can && alerts != null) { picker = "altitude" }
            }

            Section("Screens")
            val screens = ui.screens
            if (screens == null || screens.isNotEmpty()) {
                AppCardGroup {
                    if (screens == null) {
                        ValueRowContent("Screens", NO_ANSWER, false)
                    } else {
                        screens.forEachIndexed { i, items ->
                            if (i > 0) CardGroupDivider()
                            ValueRowContent("Screen ${i + 1}", items.joinToString(", ") { ActivityFaceCodec.itemName(it) }, false, note = "Read only")
                        }
                    }
                }
            }
            val text = if (ui.working) "Talking to the watch..." else ui.message
            if (text != null) {
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
                )
            }
        }
        ButtonsRow(buttons = listOf(ButtonData("Read again", onRefresh, enabled = can)))
    }
    val close = { picker = null }
    val hr = ui.heartRate
    val alerts = ui.alerts
    when (picker) {
        "hr" -> if (hr != null) ChoiceDialog("Heart rate measurement", HEART_RATE_MODES, hr.mode, { close(); onHeartRateMode(it) }, close)

        "distance" -> if (alerts != null) ChoiceDialog("Distance alert", REPEAT_OPTIONS, repeatIndex(alerts.distanceRepeat), { close(); onDistanceRepeat(repeatValue(it)) }, close)
        "calories" -> if (alerts != null) ChoiceDialog("Calories alert", REPEAT_OPTIONS, repeatIndex(alerts.caloriesRepeat), { close(); onCaloriesRepeat(repeatValue(it)) }, close)
        "altitude" -> if (alerts != null) ChoiceDialog("Altitude alert", REPEAT_OPTIONS, repeatIndex(alerts.altitudeRepeat), { close(); onAltitudeRepeat(repeatValue(it)) }, close)

        else -> Unit
    }
}

@ThemePreviews
@Composable
private fun WorkoutSettingsListPreview() {
    SubScreenPreviewWrapper {
        WorkoutSettingsListContent(
            ui = WorkoutListUi(activities = listOf(1, 2, 3, 6, 7)),
            onBack = {},
            onRefresh = {},
            onOpen = {},
        )
    }
}

@ThemePreviews
@Composable
private fun WorkoutActivityPreview() {
    SubScreenPreviewWrapper {
        WorkoutActivityContent(
            ui = WorkoutActivityUi(
                activity = 1,
                run = org.avmedia.gshockapi.io.RunMeasurementCodec.Setting(true, false, true, 1000, 3),
                heartRate = org.avmedia.gshockapi.io.HeartRateSettingCodec.Setting(1, 2, 120, 150),
                heartRateFlags = org.avmedia.gshockapi.io.HeartRateFlagsCodec.Flags(true, false, true),
                alerts = TrainingAlertCodec.Setting(300, 600, 1, 1000, 2000, 2, 50, 0, 100),
                screens = listOf(listOf(2, 3, 7), listOf(11, 19, 0)),
            ),
            onBack = {},
            onAutoPause = {},
            onAutoRunDetection = {},
            onPhoneLocation = {},
            onInZoneNotice = {},
            onUseTarget = {},
            onZoneAlert = {},
            onHeartRateMode = {},
            onDistanceRepeat = {},
            onCaloriesRepeat = {},
            onAltitudeRepeat = {},
            onRefresh = {},
        )
    }
}

private val REPEAT_OPTIONS = listOf("Off") + (1..10).map { if (it == 1) "1 time" else "$it times" } + listOf("No limit")

private fun repeatIndex(repeat: Int): Int = when (repeat) {
    in 0..10 -> repeat
    TrainingAlertCodec.NO_LIMIT -> 11
    else -> 0
}

private fun repeatValue(index: Int): Int = when (index) {
    in 0..10 -> index
    11 -> TrainingAlertCodec.NO_LIMIT
    else -> 0
}

private fun repeatText(repeat: Int): String = REPEAT_OPTIONS[repeatIndex(repeat)]

@Composable
private fun Section(title: String) {
    SectionHeader(
        title = title,
        modifier = Modifier.padding(start = 4.dp, top = 8.dp, bottom = 2.dp),
    )
}

/** One activity row inside a grouped card: its place (null when off), up and down, and the switch. */
@Composable
private fun ActivityOnRowContent(
    code: Int,
    place: Int?,
    canUp: Boolean,
    canDown: Boolean,
    enabled: Boolean,
    onEnable: (Int, Boolean) -> Unit,
    onMove: (Int, Int) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = if (place != null) "$place. ${ActivityModels.name(ActivityModels.H5600, code)}" else ActivityModels.name(ActivityModels.H5600, code),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        if (place != null) {
            val moveColors = ButtonDefaults.textButtonColors(
                disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
            )
            val movePadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
            TextButton(
                onClick = { onMove(code, -1) },
                enabled = enabled && canUp,
                colors = moveColors,
                contentPadding = movePadding,
            ) { Text("Up") }
            TextButton(
                onClick = { onMove(code, 1) },
                enabled = enabled && canDown,
                colors = moveColors,
                contentPadding = movePadding,
            ) { Text("Down") }
        }
        AppSwitch(checked = place != null, onCheckedChange = { onEnable(code, it) }, enabled = enabled)
    }
}
