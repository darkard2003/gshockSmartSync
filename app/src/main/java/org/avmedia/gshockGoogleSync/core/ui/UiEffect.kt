package org.avmedia.gshockGoogleSync.core.ui

/**
 * Shared one-shot UI effect contract emitted by ViewModels via a Channel-backed Flow.
 */
sealed interface UiEffect {
    data class ShowSnackbar(val message: String) : UiEffect
}
