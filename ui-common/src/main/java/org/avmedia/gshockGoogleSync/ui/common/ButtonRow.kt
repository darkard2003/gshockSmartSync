package org.avmedia.gshockGoogleSync.ui.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

data class ButtonData(
    val text: String,
    val onClick: () -> Unit,
    val enabled: Boolean = true,
    val style: AppButtonStyle = AppButtonStyle.Primary,
    val icon: ImageVector? = null,
    val isLoading: Boolean = false,
)

@Composable
fun ButtonsRow(
    buttons: List<ButtonData>,
    modifier: Modifier = Modifier,
    leadingContent: (@Composable () -> Unit)? = null,
    showDivider: Boolean = true,
    horizontalArrangement: Arrangement.Horizontal = Arrangement.spacedBy(10.dp),
    verticalAlignment: Alignment.Vertical = Alignment.CenterVertically,
    @Suppress("UNUSED_PARAMETER") buttonSpacing: Int = 5,
    rowPadding: Int = 12,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            if (showDivider) {
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = rowPadding.dp),
                horizontalArrangement = horizontalArrangement,
                verticalAlignment = verticalAlignment,
            ) {
                if (leadingContent != null) {
                    leadingContent()
                }
                buttons.forEach { buttonData ->
                    AppButton(
                        text = buttonData.text,
                        onClick = buttonData.onClick,
                        enabled = buttonData.enabled,
                        isLoading = buttonData.isLoading,
                        style = buttonData.style,
                        icon = buttonData.icon,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun PreviewButtonRow() {
    ButtonsRow(
        buttons = listOf(
            ButtonData(text = "First", onClick = {}, style = AppButtonStyle.Tonal),
            ButtonData(text = "Second", onClick = {}, style = AppButtonStyle.Primary),
        )
    )
}
