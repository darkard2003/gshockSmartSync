package org.avmedia.gshockGoogleSync.ui.actions

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import org.avmedia.gshockGoogleSync.R

@Composable
fun VoiceAssistView(
    isEnabled: Boolean,
    onToggle: (Boolean) -> Unit,
) {
    ActionItem(
        title = stringResource(id = R.string.start_voice_assistant),
        resourceId = R.drawable.voice_assist,
        isEnabled = isEnabled,
        onEnabledChange = onToggle,
    )
}
