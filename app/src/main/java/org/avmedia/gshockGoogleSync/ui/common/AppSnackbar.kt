package org.avmedia.gshockGoogleSync.ui.common

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.avmedia.gshockGoogleSync.core.ui.SnackbarController
import org.avmedia.gshockGoogleSync.utils.subscribeToProgressEvents
import org.avmedia.gshockapi.EventAction
import org.avmedia.gshockapi.ProgressEvents

fun AppSnackbar(message: String) {
    ProgressEvents.onNext("SnackbarMessage", message)
}

@Composable
fun PopupMessageReceiver(
    snackbarController: SnackbarController? = null,
    duration: SnackbarDuration = SnackbarDuration.Short,
) {
    val snackbarHostState = remember { SnackbarHostState() }

    DisposableEffect(snackbarController) {
        val subscriptionName = subscribeToProgressEvents(
            "PopupMessageReceiver",
            arrayOf(
                EventAction("SnackbarMessage") {
                    val message = ProgressEvents.getPayload("SnackbarMessage") as? String
                    if (!message.isNullOrEmpty() && snackbarController != null) {
                        snackbarController.showMessage(message)
                    }
                },
            )
        )
        onDispose {
            ProgressEvents.subscriber.stop(subscriptionName)
        }
    }

    LaunchedEffect(snackbarController, duration) {
        if (snackbarController != null) {
            snackbarController.messages.collect { message ->
                snackbarHostState.showSnackbar(
                    message = message,
                    duration = duration
                )
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding(),
        contentAlignment = Alignment.BottomCenter,
    ) {
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 92.dp)
        )
    }
}
