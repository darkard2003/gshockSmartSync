package org.avmedia.gshockGoogleSync.core.ui

import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Process-wide mediator for transient snackbar messages.
 *
 * Collected once by PopupMessageReceiver in MainActivity so messages from
 * both ViewModels and background singletons share a single FIFO queue.
 */
@Singleton
class SnackbarController @Inject constructor() {
    private val _messages = Channel<String>(Channel.BUFFERED)
    val messages: Flow<String> = _messages.receiveAsFlow()

    fun showMessage(message: String) {
        _messages.trySend(message)
    }
}
