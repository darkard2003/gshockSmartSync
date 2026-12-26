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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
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
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import org.avmedia.gshockGoogleSync.ActionContainer
import org.avmedia.gshockGoogleSync.R
import org.avmedia.gshockGoogleSync.ui.common.AppCard
import org.avmedia.gshockGoogleSync.ui.common.AppIconFromResource
import org.avmedia.gshockGoogleSync.ui.common.AppPhoneInputDialog
import org.avmedia.gshockGoogleSync.ui.common.ValueChip

@Composable
fun PhoneView(actionsViewModel: ActionsViewModel = hiltViewModel()) {
    val defaultPhone = "000-000-0000"

    var isEnabled by remember {
        mutableStateOf(actionsViewModel.isEnabled(ActionContainer.PhoneDialAction::class.java))
    }
    var phoneNumber by remember {
        mutableStateOf(
            actionsViewModel.phoneNumber().takeIf { it.isNotBlank() }?.trim() ?: defaultPhone
        )
    }
    PhoneViewContent(
        isEnabled = isEnabled,
        phoneNumber = phoneNumber,
        defaultPhone = defaultPhone,
        onEnabledChange = { newValue ->
            isEnabled = newValue
            actionsViewModel.setEnabled(ActionContainer.PhoneDialAction::class.java, newValue)
        },
        onPhoneNumberChanged = { newPhone ->
            phoneNumber = newPhone
            actionsViewModel.setPhoneNumber(newPhone)
        },
    )
}

@Composable
internal fun PhoneViewContent(
    isEnabled: Boolean,
    phoneNumber: String,
    defaultPhone: String = "000-000-0000",
    onEnabledChange: (Boolean) -> Unit,
    onPhoneNumberChanged: (String) -> Unit,
) {
    var showDialog by remember { mutableStateOf(false) }

    val badgeColor = if (isEnabled) {
        MaterialTheme.colorScheme.errorContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainerHighest
    }
    val iconTint = if (isEnabled) {
        MaterialTheme.colorScheme.onErrorContainer
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    val isUnset = phoneNumber.isBlank() || phoneNumber == defaultPhone
    val chipLabel = if (isUnset) stringResource(id = R.string.set_phone_number) else phoneNumber

    AppCard(modifier = Modifier.fillMaxWidth()) {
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
                    resourceId = R.drawable.phone,
                    contentDescription = "",
                    tint = iconTint,
                    size = 22.dp,
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = stringResource(id = R.string.make_phonecall),
                    style = MaterialTheme.typography.titleMedium,
                    color = if (isEnabled) MaterialTheme.colorScheme.onSurface
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                )

                ValueChip(
                    text = chipLabel,
                    onClick = { showDialog = true },
                    trailingIcon = Icons.Rounded.Edit,
                    containerColor = if (isUnset) {
                        MaterialTheme.colorScheme.surfaceContainerHighest
                    } else {
                        MaterialTheme.colorScheme.secondaryContainer
                    },
                    contentColor = if (isUnset) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    },
                )

                if (showDialog) {
                    AppPhoneInputDialog(
                        initialPhoneNumber = phoneNumber,
                        onDismiss = { showDialog = false },
                        onPhoneNumberValidated = { newValue ->
                            val newPhone = newValue.ifEmpty { defaultPhone }
                            showDialog = false
                            onPhoneNumberChanged(newPhone)
                        }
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
