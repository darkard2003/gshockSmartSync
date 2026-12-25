package org.avmedia.gshockGoogleSync.core.navigation

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.avmedia.gshockGoogleSync.AppScreen
import org.avmedia.gshockGoogleSync.core.ui.SnackbarController
import org.junit.Assert.assertEquals
import org.junit.Test

class AppStateHolderTest {

    @Test
    fun initialScreen_isInitial() {
        val holder = AppStateHolder(SnackbarController())
        assertEquals(AppScreen.INITIAL, holder.currentScreen.value)
    }

    @Test
    fun transitions_updateCurrentScreen() {
        val holder = AppStateHolder(SnackbarController())

        holder.showPreConnectionScreen()
        assertEquals(AppScreen.PRE_CONNECTION, holder.currentScreen.value)

        holder.showRunActionsScreen()
        assertEquals(AppScreen.RUN_ACTIONS, holder.currentScreen.value)

        holder.goToNavigationScreen()
        assertEquals(AppScreen.MAIN_NAVIGATION, holder.currentScreen.value)

        holder.showInitialScreen()
        assertEquals(AppScreen.INITIAL, holder.currentScreen.value)
    }

    @Test
    fun showError_updatesStateAndEmitsSnackbar() = runBlocking {
        val snackbarController = SnackbarController()
        val holder = AppStateHolder(snackbarController)

        holder.showError("Watch disconnected")

        assertEquals(AppScreen.ERROR, holder.currentScreen.value)
        assertEquals("Watch disconnected", holder.errorMessage.value)
        assertEquals("Watch disconnected", snackbarController.messages.first())
    }
}
