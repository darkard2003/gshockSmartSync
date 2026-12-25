package org.avmedia.gshockGoogleSync.ui.actions

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import org.avmedia.gshockGoogleSync.R

@Composable
fun PlayPauseView(
    isEnabled: Boolean,
    onToggle: (Boolean) -> Unit,
) {
    ActionItem(
        title = stringResource(id = R.string.play_pause),
        resourceId = R.drawable.play_pause,
        infoText = stringResource(id = R.string.play_pause_info),
        isEnabled = isEnabled,
        onEnabledChange = onToggle,
    )
}
