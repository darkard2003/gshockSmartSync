package org.avmedia.gshockGoogleSync.core.ui

import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class SnackbarControllerTest {

    @Test
    fun showMessage_deliversMessagesInFifoOrder() = runBlocking {
        val controller = SnackbarController()

        controller.showMessage("First")
        controller.showMessage("Second")
        controller.showMessage("Third")

        val received = controller.messages.take(3).toList()
        assertEquals(listOf("First", "Second", "Third"), received)
    }
}
