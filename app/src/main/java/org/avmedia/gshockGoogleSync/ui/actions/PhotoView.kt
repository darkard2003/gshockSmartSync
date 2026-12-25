package org.avmedia.gshockGoogleSync.ui.actions

import AppSwitch
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import org.avmedia.gshockGoogleSync.ActionContainer
import org.avmedia.gshockGoogleSync.R
import org.avmedia.gshockGoogleSync.ui.common.AppCard
import org.avmedia.gshockGoogleSync.ui.common.AppIconFromResource
import org.avmedia.gshockGoogleSync.ui.common.SegmentedOptionRow

@Composable
fun PhotoView(actionsViewModel: ActionsViewModel = hiltViewModel()) {
    var isEnabled by remember {
        mutableStateOf(actionsViewModel.isEnabled(ActionContainer.PhotoAction::class.java))
    }
    var cameraOrientation by remember { mutableStateOf(actionsViewModel.cameraOrientation()) }

    PhotoViewContent(
        isEnabled = isEnabled,
        cameraOrientation = cameraOrientation,
        onEnabledChange = { newValue ->
            isEnabled = newValue
            actionsViewModel.setEnabled(ActionContainer.PhotoAction::class.java, newValue)
        },
        onOrientationChange = { orientation ->
            cameraOrientation = orientation
            actionsViewModel.setCameraOrientation(orientation)
        },
    )
}

@Composable
internal fun PhotoViewContent(
    isEnabled: Boolean,
    cameraOrientation: ActionContainer.CameraOrientation,
    onEnabledChange: (Boolean) -> Unit,
    onOrientationChange: (ActionContainer.CameraOrientation) -> Unit,
) {
    val badgeColor = if (isEnabled) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainerHighest
    }
    val iconTint = if (isEnabled) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    AppCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(badgeColor),
                    contentAlignment = Alignment.Center,
                ) {
                    AppIconFromResource(
                        resourceId = R.drawable.camera,
                        tint = iconTint,
                        size = 22.dp,
                    )
                }

                Text(
                    text = stringResource(id = R.string.take_photo),
                    style = MaterialTheme.typography.titleMedium,
                    color = if (isEnabled) MaterialTheme.colorScheme.onSurface
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )

                AppSwitch(
                    checked = isEnabled,
                    onCheckedChange = onEnabledChange,
                )
            }

            SegmentedOptionRow(
                options = listOf(
                    stringResource(id = R.string.front_cam),
                    stringResource(id = R.string.back_cam),
                ),
                selectedIndex = if (cameraOrientation == ActionContainer.CameraOrientation.FRONT) 0 else 1,
                onOptionSelected = { index ->
                    val orientation = if (index == 0) {
                        ActionContainer.CameraOrientation.FRONT
                    } else {
                        ActionContainer.CameraOrientation.BACK
                    }
                    onOrientationChange(orientation)
                },
                enabled = isEnabled,
            )
        }
    }
}
