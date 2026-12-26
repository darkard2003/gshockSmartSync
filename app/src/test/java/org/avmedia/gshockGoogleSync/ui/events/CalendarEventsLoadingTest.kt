package org.avmedia.gshockGoogleSync.ui.events

import android.app.Application
import android.content.ContentResolver
import android.content.Context
import android.content.ContextWrapper
import android.net.Uri
import android.provider.CalendarContract
import androidx.lifecycle.ViewModelStore
import androidx.test.core.app.ApplicationProvider
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.avmedia.gshockGoogleSync.ActionContainer
import org.avmedia.gshockGoogleSync.di.GShockRepository
import org.avmedia.gshockGoogleSync.scratchpad.EventStorage
import org.avmedia.gshockGoogleSync.session.SessionManager
import org.avmedia.gshockapi.ProgressEvents
import org.avmedia.gshockapi.model.Event
import org.avmedia.gshockapi.model.EventDate
import org.avmedia.gshockapi.model.RepeatPeriod
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Month
import java.util.concurrent.atomic.AtomicReference

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class CalendarEventsLoadingTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var appContext: Context
    private lateinit var viewModelStore: ViewModelStore

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        appContext = ApplicationProvider.getApplicationContext<Application>()
        viewModelStore = ViewModelStore()
    }

    @After
    fun tearDown() {
        viewModelStore.clear()
        Dispatchers.resetMain()
    }

    private fun makeEvent(index: Int, enabled: Boolean): Event = Event(
        title = "Event $index",
        startDate = EventDate(2027, Month.JANUARY, index + 1),
        endDate = EventDate(2027, Month.JANUARY, index + 1),
        repeatPeriod = RepeatPeriod.NEVER,
        daysOfWeek = null,
        enabled = enabled,
        incompatible = false,
    )

    private fun waitForEvents(vm: EventViewModel, expectedSize: Int) {
        val deadline = System.currentTimeMillis() + 3_000L
        while (System.currentTimeMillis() < deadline) {
            testDispatcher.scheduler.runCurrent()
            if (vm.events.value.size == expectedSize) return
            Thread.sleep(15L)
        }
    }

    private fun createViewModel(
        key: String,
        calendarEvents: CalendarEvents,
        manualMode: Boolean = false,
    ): EventViewModel {
        val api = mockk<GShockRepository>(relaxed = true)
        val eventStorage = mockk<EventStorage>(relaxed = true) {
            every { isManualMode() } returns manualMode
        }
        return EventViewModel(
            api = api,
            calendarEvents = calendarEvents,
            eventStorage = eventStorage,
            actionContainer = mockk<ActionContainer>(relaxed = true),
            sessionManager = SessionManager(api),
            appContext = appContext,
        ).also { viewModelStore.put(key, it) }
    }

    @Test
    fun calendarMode_showsAllUpcomingEventsAndEnablesOnlyNextFive() = runTest(testDispatcher) {
        val eightEvents = ArrayList((0 until 8).map { makeEvent(it, enabled = it < 5) })
        val calendarEvents = mockk<CalendarEvents>(relaxed = true) {
            every { getEventsFromCalendar() } returns eightEvents
        }

        val vm = createViewModel("allEvents", calendarEvents)
        waitForEvents(vm, expectedSize = 8)

        val loaded = vm.events.value
        assertEquals("Calendar mode must show all upcoming events, not cap to 5", 8, loaded.size)
        assertEquals(listOf(true, true, true, true, true, false, false, false), loaded.map { it.enabled })
    }

    @Test
    fun calendarMode_capsEnabledAtFiveEvenIfCalendarReturnsMoreEnabled() = runTest(testDispatcher) {
        val eightAllEnabled = ArrayList((0 until 8).map { makeEvent(it, enabled = true) })
        val calendarEvents = mockk<CalendarEvents>(relaxed = true) {
            every { getEventsFromCalendar() } returns eightAllEnabled
        }

        val vm = createViewModel("capFive", calendarEvents)
        waitForEvents(vm, expectedSize = 8)

        val loaded = vm.events.value
        assertEquals(8, loaded.size)
        assertEquals(5, loaded.count { it.enabled })
        assertEquals(listOf(true, true, true, true, true, false, false, false), loaded.map { it.enabled })
    }

    @Test
    fun calendarMode_keepEnabledFlagsNeverExceedsFiveWhenNewEventArrives() = runTest(testDispatcher) {
        val initial = ArrayList((1..6).map { makeEvent(it, enabled = it <= 5) })
        val calendarEvents = mockk<CalendarEvents>(relaxed = true) {
            every { getEventsFromCalendar() } returns initial
        }

        val vm = createViewModel("newEventCap", calendarEvents)
        waitForEvents(vm, expectedSize = 6)
        assertEquals(5, vm.events.value.count { it.enabled })

        // New event #0 inserted at top; #1..#5 were previously enabled in known map
        val updated = ArrayList((0..6).map { makeEvent(it, enabled = it < 5) })
        ProgressEvents.onNext("CalendarUpdated", updated)
        testDispatcher.scheduler.runCurrent()

        assertEquals(7, vm.events.value.size)
        assertEquals(
            "Enabled events must never exceed MAX_REMINDERS (5) when a new event arrives",
            5,
            vm.events.value.count { it.enabled },
        )
    }

    @Test
    fun calendarMode_queriesCalendarOffMainThread() = runTest(testDispatcher) {
        val testThreadId = Thread.currentThread().threadId()
        val queryThreadId = AtomicReference<Long?>(null)
        val calendarEvents = mockk<CalendarEvents>(relaxed = true) {
            every { getEventsFromCalendar() } answers {
                queryThreadId.set(Thread.currentThread().threadId())
                arrayListOf(makeEvent(0, enabled = true))
            }
        }

        val vm = createViewModel("offMain", calendarEvents)
        waitForEvents(vm, expectedSize = 1)

        assertNotEquals(
            "getEventsFromCalendar() must run on Dispatchers.IO, not block the main/test thread",
            testThreadId,
            queryThreadId.get(),
        )
    }

    @Test
    fun calendarEvents_selectionHasNoUnboundPlaceholderWithNullArgs() {
        val instancesSelection = AtomicReference<String?>(null)
        val instancesArgs = AtomicReference<Array<String>?>(null)

        val mockCr = mockk<ContentResolver>(relaxed = true) {
            every { query(any<Uri>(), any(), any(), any(), any()) } answers {
                val uri = firstArg<Uri>()
                if (uri.toString().startsWith(CalendarContract.Instances.CONTENT_URI.toString())) {
                    instancesSelection.set(thirdArg<String?>())
                    instancesArgs.set(arg<Array<String>?>(3))
                }
                null
            }
        }
        val fakeContext = object : ContextWrapper(appContext) {
            override fun getContentResolver(): ContentResolver = mockCr
        }

        CalendarEvents(RRuleValues(appContext), fakeContext).getEventsFromCalendar()

        val selection = instancesSelection.get()
        val args = instancesArgs.get()
        assertTrue("Expected non-null calendar instances selection", selection != null)
        if (args == null) {
            assertFalse(
                "Selection must not contain unbound '?' placeholder when selectionArgs is null: $selection",
                selection!!.contains("?"),
            )
        }
    }
}
