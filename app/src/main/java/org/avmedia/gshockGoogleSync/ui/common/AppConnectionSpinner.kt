package org.avmedia.gshockGoogleSync.ui.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.avmedia.gshockapi.EventAction
import org.avmedia.gshockapi.ProgressEvents

@Composable
fun AppConnectionSpinner(modifier: Modifier = Modifier) {
    var isVisible by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        val name = "AppConnectionSpinner-${java.util.UUID.randomUUID()}"
        var isInitial = true

        val eventActions = arrayOf(
            EventAction("ConnectionStarted") {
                if (!isInitial) {
                    isVisible = true
                }
            },
            EventAction("WatchInitializationCompleted") { isVisible = false },
            EventAction("ConnectionFailed") { isVisible = false },
            EventAction("Disconnect") { isVisible = false },
            EventAction("ApiError") { isVisible = false }
        )
        ProgressEvents.runEventActions(name, eventActions)

        android.os.Handler(android.os.Looper.getMainLooper()).post { isInitial = false }

        onDispose { ProgressEvents.subscriber.stop(name) }
    }

    if (isVisible) {
        Surface(
            modifier = modifier,
            shape = CircleShape,
            color = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            tonalElevation = 2.dp,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(14.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = "Connecting…",
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        }
    }
}
