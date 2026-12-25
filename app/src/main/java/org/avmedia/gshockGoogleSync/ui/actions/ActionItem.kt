package org.avmedia.gshockGoogleSync.ui.actions

import AppSwitch
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import org.avmedia.gshockGoogleSync.ActionContainer
import org.avmedia.gshockGoogleSync.R
import org.avmedia.gshockGoogleSync.ui.common.AppCard
import org.avmedia.gshockGoogleSync.ui.common.AppIconFromResource
import org.avmedia.gshockGoogleSync.ui.common.InfoButton

@Composable
fun ActionItem(
    modifier: Modifier = Modifier,
    title: String,
    isEnabled: Boolean,
    onEnabledChange: (Boolean) -> Unit,
    infoText: String? = null,
    resourceId: Int = R.drawable.generic_action_item,
    /** When set, a small configure button sits next to the switch. */
    onConfigure: (() -> Unit)? = null,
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

    AppCard(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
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
                    resourceId = resourceId,
                    tint = iconTint,
                    size = 22.dp,
                )
            }

            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (isEnabled) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                infoText?.let {
                    InfoButton(infoText = it)
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                onConfigure?.let {
                    IconButton(onClick = it) {
                        Icon(
                            imageVector = Icons.Outlined.Settings,
                            contentDescription = stringResource(id = R.string.settings),
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
                AppSwitch(
                    checked = isEnabled,
                    onCheckedChange = onEnabledChange,
                )
            }
        }
    }
}

/**
 * An [ActionItem] bound to the enabled flag of the action registered under [actionClass].
 * Toggling the switch saves immediately via [ActionsViewModel.setEnabled].
 */
@Composable
fun <T : ActionContainer.Action> ToggleActionView(
    actionClass: Class<T>,
    titleRes: Int,
    iconRes: Int,
    actionsViewModel: ActionsViewModel,
    infoRes: Int? = null,
) {
    var isEnabled by remember { mutableStateOf(actionsViewModel.isEnabled(actionClass)) }

    ActionItem(
        title = stringResource(id = titleRes),
        resourceId = iconRes,
        infoText = infoRes?.let { stringResource(id = it) },
        isEnabled = isEnabled,
        onEnabledChange = { newValue ->
            isEnabled = newValue
            actionsViewModel.setEnabled(actionClass, newValue)
        }
    )
}
