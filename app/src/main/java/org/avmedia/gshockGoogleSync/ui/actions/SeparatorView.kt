package org.avmedia.gshockGoogleSync.ui.actions

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import org.avmedia.gshockGoogleSync.R
import org.avmedia.gshockGoogleSync.ui.common.SectionHeader

@Composable
fun SeparatorView() {
    SectionHeader(
        title = stringResource(id = R.string.emergency_actions).trimEnd(':', '：').trimEnd(),
        modifier = Modifier.padding(start = 4.dp, top = 12.dp, bottom = 2.dp),
    )
}
