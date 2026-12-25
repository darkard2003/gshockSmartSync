package org.avmedia.gshockGoogleSync.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import org.avmedia.gshockGoogleSync.R
import org.avmedia.gshockGoogleSync.ui.common.InfoButton
import org.avmedia.gshockGoogleSync.ui.common.ValueChip
import org.avmedia.gshockGoogleSync.ui.common.ValueSelectionDialog

@Composable
fun FineAdjustmentRow(
    modifier: Modifier = Modifier,
    value: Int,
    onValueChange: (Int) -> Unit
) {
    var showDialog by remember { mutableStateOf(false) }

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = stringResource(id = R.string.fine_adjustment),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f, fill = false),
            )
            InfoButton(
                infoText = stringResource(id = R.string.fine_adjustment_info)
            )
        }

        ValueChip(
            text = "$value ms",
            onClick = { showDialog = true },
        )

        if (showDialog) {
            ValueSelectionDialog(
                initialValue = value,
                range = -10000..10000,
                step = 100,
                onDismiss = { showDialog = false },
                onConfirm = { newValue ->
                    showDialog = false
                    onValueChange(newValue)
                },
                title = stringResource(R.string.fine_adjustment),
                label = stringResource(R.string.ms_between_10000_and_10000),
                unit = " ms"
            )
        }
    }
}
