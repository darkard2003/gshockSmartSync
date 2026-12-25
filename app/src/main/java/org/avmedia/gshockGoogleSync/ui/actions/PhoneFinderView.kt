package org.avmedia.gshockGoogleSync.ui.actions

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import org.avmedia.gshockGoogleSync.R

@Composable
fun PhoneFinderView(
    isEnabled: Boolean,
    onToggle: (Boolean) -> Unit,
) {
    ActionItem(
        title = stringResource(id = R.string.find_phone),
        resourceId = R.drawable.find_phone,
        isEnabled = isEnabled,
        onEnabledChange = onToggle,
    )
}
