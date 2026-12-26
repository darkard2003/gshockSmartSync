package org.avmedia.gshockGoogleSync.ui.common

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

private val WHITESPACE_REGEX = Regex("\\s+")

enum class AppButtonStyle {
    Primary,
    Tonal,
    Outlined,
}

@Composable
fun AppButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    style: AppButtonStyle = AppButtonStyle.Primary,
    icon: ImageVector? = null,
) {
    val isInteractive = enabled && !isLoading
    val buttonModifier = modifier.heightIn(min = 48.dp)
    val shape = RoundedCornerShape(14.dp)
    val contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp)
    val singleLineText = text.replace('\n', ' ').replace(WHITESPACE_REGEX, " ").trim()

    val content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit = {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(16.dp),
                strokeWidth = 2.dp,
                color = LocalContentColor.current,
            )
            Spacer(modifier = Modifier.width(8.dp))
        } else if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
        }
        Text(
            text = singleLineText,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }

    when (style) {
        AppButtonStyle.Primary -> Button(
            onClick = onClick,
            modifier = buttonModifier,
            enabled = isInteractive,
            shape = shape,
            contentPadding = contentPadding,
            content = content,
        )

        AppButtonStyle.Tonal -> FilledTonalButton(
            onClick = onClick,
            modifier = buttonModifier,
            enabled = isInteractive,
            shape = shape,
            contentPadding = contentPadding,
            content = content,
        )

        AppButtonStyle.Outlined -> OutlinedButton(
            onClick = onClick,
            modifier = buttonModifier,
            enabled = isInteractive,
            shape = shape,
            border = BorderStroke(
                1.dp,
                if (isInteractive) {
                    MaterialTheme.colorScheme.outline
                } else {
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                }
            ),
            colors = ButtonDefaults.outlinedButtonColors(
                disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
            ),
            contentPadding = contentPadding,
            content = content,
        )
    }
}
