package org.avmedia.gshockGoogleSync.ui.time

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import org.avmedia.gshockGoogleSync.theme.TelemetryValueTextStyle
import org.avmedia.gshockGoogleSync.ui.common.LocalWatchFeatureManager

@Composable
fun HomeTime(
    homeTime: String,
    modifier: Modifier = Modifier,
    defaultText: String = "",
    textAlign: TextAlign? = null,
) {
    val watchFeatureManager = LocalWatchFeatureManager.current
    val text = if (watchFeatureManager.isFeatureSupported("time.world_cities")) {
        homeTime
    } else {
        defaultText
    }

    Text(
        text = text.ifBlank { "—" },
        style = TelemetryValueTextStyle,
        color = MaterialTheme.colorScheme.onSurface,
        textAlign = textAlign,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier,
    )
}

@Preview(showBackground = true)
@Composable
fun PreviewHomeTime() {
    org.avmedia.gshockGoogleSync.ui.common.PreviewContainer {
        HomeTime(homeTime = "CALCUTTA")
    }
}
