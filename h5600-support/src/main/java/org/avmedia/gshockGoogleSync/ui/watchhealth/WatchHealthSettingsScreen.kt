package org.avmedia.gshockGoogleSync.ui.watchhealth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import org.avmedia.gshockGoogleSync.h5600.R
import org.avmedia.gshockGoogleSync.ui.common.AppCardGroup
import org.avmedia.gshockGoogleSync.ui.common.AppSubScreen
import org.avmedia.gshockGoogleSync.ui.common.ButtonData
import org.avmedia.gshockGoogleSync.ui.common.ButtonsRow
import org.avmedia.gshockGoogleSync.ui.common.CardGroupDivider
import org.avmedia.gshockGoogleSync.ui.common.SectionHeader
import org.avmedia.gshockGoogleSync.ui.common.SubScreenPreviewWrapper
import org.avmedia.gshockGoogleSync.ui.common.ThemePreviews
import org.avmedia.gshockapi.io.StepGoalCodec
import org.avmedia.gshockapi.io.LengthUnit
import org.avmedia.gshockapi.io.PhysicalSettingsCodec

/** Which dialog is open. */
internal sealed class Editing {
    data object HeartRate : Editing()
    data object Bedtime : Editing()
    data object WakeUp : Editing()
    data object NightStart : Editing()
    data object NightEnd : Editing()
    data object LengthUnit : Editing()
    data object StepGoal : Editing()
    data object Height : Editing()
    data object Weight : Editing()
    data object Sex : Editing()
    data object BirthDate : Editing()
    data object Background : Editing()
    data object MaxHr : Editing()
    data object RestingHr : Editing()
    data object Vo2 : Editing()
}

internal val HEART_RATE_MODES = listOf("Off", "Only during activities", "Always")

/** Heart-rate measurement, sleep times, night window, step reminder, unit, step goal, profile. The smart alarm is on the Alarms tab. */
@Composable
fun WatchHealthSettingsScreen(
    onBack: () -> Unit,
    viewModel: WatchHealthSettingsViewModel = hiltViewModel(),
) {
    val ui by viewModel.ui.collectAsState()
    WatchHealthSettingsContent(ui, onBack, viewModel)
}

@Composable
fun WatchHealthSettingsContent(
    ui: WatchHealthUi,
    onBack: () -> Unit,
    viewModel: WatchHealthSettingsViewModel,
) = WatchHealthSettingsContent(
    ui = ui,
    onBack = onBack,
    onStepReminder = viewModel::setStepReminder,
    onRefresh = viewModel::refresh,
    editDialogsSlot = { editing, close -> EditDialogs(ui, editing, close, viewModel) },
)

@Composable
internal fun WatchHealthSettingsContent(
    ui: WatchHealthUi,
    onBack: () -> Unit,
    onStepReminder: (Boolean) -> Unit,
    onRefresh: () -> Unit,
    editDialogsSlot: @Composable (Editing?, () -> Unit) -> Unit = { _, _ -> },
) {
    var editing by remember { mutableStateOf<Editing?>(null) }
    val can = !ui.working
    AppSubScreen(title = "Watch health settings", onBack = onBack) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            SectionHeader(
                title = stringResource(R.string.watch_health_section_profile),
                modifier = Modifier.padding(start = 4.dp),
            )
            AppCardGroup {
                ProfileRows(ui) { editing = it }
            }

            val hr = ui.heartRate
            SectionHeader(
                title = stringResource(R.string.watch_health_section_fitness_hr),
                modifier = Modifier.padding(start = 4.dp, top = 6.dp),
            )
            AppCardGroup {
                BodyFitnessRows(ui) { editing = it }
                CardGroupDivider()
                ValueRowContent("Heart rate measurement", hr?.let { HEART_RATE_MODES[it.mode] } ?: "-", can && hr != null) { editing = Editing.HeartRate }
            }

            val sleep = ui.sleep
            val basic = ui.basic
            SectionHeader(
                title = stringResource(R.string.watch_health_section_sleep_night),
                modifier = Modifier.padding(start = 4.dp, top = 6.dp),
            )
            AppCardGroup {
                ValueRowContent("Bedtime", sleep?.let { hhmm(it.bedtime) } ?: "-", can && sleep != null) { editing = Editing.Bedtime }
                CardGroupDivider()
                ValueRowContent("Wake-up time", sleep?.let { hhmm(it.wakeUp) } ?: "-", can && sleep != null) { editing = Editing.WakeUp }
                CardGroupDivider()
                ValueRowContent("Night window starts", basic?.let { hhmm(it.nightStart) } ?: "-", can && basic != null) { editing = Editing.NightStart }
                CardGroupDivider()
                ValueRowContent("Night window ends", basic?.let { hhmm(it.nightEnd) } ?: "-", can && basic != null) { editing = Editing.NightEnd }
            }

            SectionHeader(
                title = stringResource(R.string.watch_health_section_activity_units),
                modifier = Modifier.padding(start = 4.dp, top = 6.dp),
            )
            AppCardGroup {
                SwitchRowContent("Step reminder", basic?.stepReminder ?: false, can && basic != null, onChange = onStepReminder)
                CardGroupDivider()
                ValueRowContent(
                    title = "Length unit",
                    value = basic?.unit?.label ?: "-",
                    enabled = can && basic != null,
                ) { editing = Editing.LengthUnit }
                CardGroupDivider()
                ValueRowContent("Step goal", ui.stepGoal?.toString() ?: "-", can && ui.stepGoal != null) { editing = Editing.StepGoal }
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
        ButtonsRow(
            buttons = listOf(
                ButtonData("Read again", onRefresh, enabled = can),
            ),
        )
    }
    editDialogsSlot(editing) { editing = null }
}

@ThemePreviews
@Composable
private fun WatchHealthSettingsScreenPreview() {
    SubScreenPreviewWrapper {
        WatchHealthSettingsContent(
            ui = WatchHealthUi(
                heartRate = org.avmedia.gshockapi.io.HeartRateSettingCodec.Setting(2, 2, 120, 130),
                sleep = PhysicalSettingsCodec.Sleep(23 to 15, 6 to 45),
                body = PhysicalSettingsCodec.Body(3, 190, 58, 45, maxHrByUser = true, restingHrByUser = false, vo2maxByUser = false),
                basic = org.avmedia.gshockapi.io.BasicHealthFieldsCodec.Fields(LengthUnit.KM, true, 22 to 30, 6 to 15),
                stepGoal = 8000,
                profile = org.avmedia.gshockapi.io.ProfileCodec.Profile(170, 70, 1990, 1, 1, true, imperialLength = false),
            ),
            onBack = {},
            onStepReminder = {},
            onRefresh = {},
        )
    }
}

@Composable
private fun EditDialogs(
    ui: WatchHealthUi,
    editing: Editing?,
    close: () -> Unit,
    viewModel: WatchHealthSettingsViewModel,
) {
    val hr = ui.heartRate
    val sleep = ui.sleep
    val basic = ui.basic
    val profile = ui.profile
    val body = ui.body
    when (editing) {
        Editing.HeartRate ->
            if (hr != null) {
                ChoiceDialog("Heart rate measurement", HEART_RATE_MODES, hr.mode, { close(); viewModel.setHeartRateMode(it) }, close)
            }
        Editing.Bedtime ->
            if (sleep != null) TimeDialog(sleep.bedtime.first, sleep.bedtime.second, { h, m -> close(); viewModel.setBedtime(h, m) }, close)
        Editing.WakeUp ->
            if (sleep != null) TimeDialog(sleep.wakeUp.first, sleep.wakeUp.second, { h, m -> close(); viewModel.setWakeUp(h, m) }, close)
        Editing.NightStart ->
            if (basic != null) {
                TimeDialog(basic.nightStart.first, basic.nightStart.second, { h, m -> close(); viewModel.setNightWindow(h to m, basic.nightEnd) }, close)
            }
        Editing.NightEnd ->
            if (basic != null) {
                TimeDialog(basic.nightEnd.first, basic.nightEnd.second, { h, m -> close(); viewModel.setNightWindow(basic.nightStart, h to m) }, close)
            }
        Editing.LengthUnit ->
            if (basic != null) {
                val units = org.avmedia.gshockapi.io.LengthUnit.entries
                ChoiceDialog("Length unit", units.map { it.label }, units.indexOf(basic.unit), { close(); viewModel.setLengthUnit(units[it]) }, close)
            }
        Editing.StepGoal ->
            ui.stepGoal?.let {
                NumberDialog("Step goal", it, StepGoalCodec.MIN_STEPS..StepGoalCodec.MAX_STEPS, { v -> close(); viewModel.setStepGoal(v) }, close)
            }
        Editing.Height ->
            if (profile != null) {
                NumberDialog("Height, ${BodyUnits.heightUnit(profile)}", profile.height, BodyUnits.heightRange(profile), { v -> close(); viewModel.setHeightAndWeight(v, profile.weight) }, close)
            }
        Editing.Weight ->
            if (profile != null) {
                NumberDialog("Weight, ${BodyUnits.weightUnit(profile)}", profile.weight, BodyUnits.weightRange(profile), { v -> close(); viewModel.setHeightAndWeight(profile.height, v) }, close)
            }
        Editing.Sex ->
            if (profile != null) {
                ChoiceDialog("Sex", listOf("Male", "Female"), if (profile.female) 1 else 0, { close(); viewModel.setFemale(it == 1) }, close)
            }
        Editing.BirthDate -> if (profile != null) BirthDateDialog(profile, close, viewModel)
        Editing.Background ->
            if (body != null) {
                ChoiceDialog("Training background", PhysicalSettingsCodec.TRAINING_BACKGROUNDS, body.trainingBackground, { close(); viewModel.setTrainingBackground(it) }, close)
            }
        Editing.MaxHr ->
            if (body != null) NumberDialog("Highest heart rate, bpm", body.maxHr, PhysicalSettingsCodec.MAX_HR_RANGE, { close(); viewModel.setMaxHeartRate(it) }, close)
        Editing.RestingHr ->
            if (body != null) NumberDialog("Resting heart rate, bpm", body.restingHr, PhysicalSettingsCodec.RESTING_HR_RANGE, { close(); viewModel.setRestingHeartRate(it) }, close)
        Editing.Vo2 ->
            if (body != null) NumberDialog("VO2max", body.vo2max, PhysicalSettingsCodec.VO2MAX_RANGE, { close(); viewModel.setVo2max(it) }, close)
        null -> Unit
    }
}
