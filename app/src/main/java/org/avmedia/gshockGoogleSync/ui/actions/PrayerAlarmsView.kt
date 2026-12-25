package org.avmedia.gshockGoogleSync.ui.actions

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import org.avmedia.gshockGoogleSync.R

@Composable
fun PrayerAlarmsView(
    isEnabled: Boolean,
    onToggle: (Boolean) -> Unit,
) {
    ActionItem(
        title = stringResource(id = R.string.set_prayer_alarms),
        resourceId = R.drawable.prayer_times,
        infoText = stringResource(id = R.string.prayer_times_info),
        isEnabled = isEnabled,
        onEnabledChange = onToggle,
    )
}
