package org.avmedia.gshockGoogleSync.ui.common

import android.text.Html
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.avmedia.gshockGoogleSync.uicommon.R

@Composable
fun InfoButton(
    infoText: String,
    modifier: Modifier = Modifier,
    iconSize: Dp = 20.dp,
    iconTint: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    dialogTitle: String = stringResource(id = R.string.info),
    confirmButtonText: String = stringResource(id = R.string.ok),
    htmlMode: Int = Html.FROM_HTML_MODE_LEGACY
) {
    var showDialog by remember { mutableStateOf(false) }

    IconButton(
        onClick = { showDialog = true },
        modifier = modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
    ) {
        Icon(
            imageVector = Icons.Outlined.Info,
            contentDescription = dialogTitle,
            tint = iconTint,
            modifier = Modifier.size(iconSize.coerceAtMost(24.dp))
        )
    }

    if (showDialog) {
        AlertDialog(
            onDismissRequest = { showDialog = false },
            shape = MaterialTheme.shapes.large,
            title = {
                Text(
                    text = dialogTitle,
                    style = MaterialTheme.typography.headlineSmall,
                )
            },
            text = {
                Text(
                    text = Html.fromHtml(infoText, htmlMode).toString(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            confirmButton = {
                TextButton(onClick = { showDialog = false }) {
                    Text(text = confirmButtonText)
                }
            }
        )
    }
}
