package org.avmedia.gshockGoogleSync.ui.settings

import AppSwitch
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.avmedia.gshockGoogleSync.ui.common.AppCard
import org.avmedia.gshockGoogleSync.ui.common.WatchFeature

@Composable
fun BasicSettings(
    title: String,
    isSwitchOn: Boolean,
    featureId: String? = null,
    onSwitchToggle: (Boolean) -> Unit
) {
    val content = @Composable {
        AppCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )

                AppSwitch(
                    checked = isSwitchOn,
                    onCheckedChange = onSwitchToggle,
                )
            }
        }
    }

    if (featureId != null) {
        WatchFeature(id = featureId) {
            content()
        }
    } else {
        content()
    }
}

@Preview(showBackground = true)
@Composable
fun PreviewBasicSettings() {
    org.avmedia.gshockGoogleSync.ui.common.PreviewContainer {
        BasicSettings(
            title = "Basic Settings",
            isSwitchOn = true,
            onSwitchToggle = {})
    }
}
