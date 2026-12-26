package org.avmedia.gshockGoogleSync.regression

import android.app.Application
import android.content.Context
import androidx.lifecycle.ViewModelStore
import androidx.test.core.app.ApplicationProvider
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.avmedia.gshockGoogleSync.ActionContainer
import org.avmedia.gshockGoogleSync.core.ui.ensureMinBusyDuration
import org.avmedia.gshockGoogleSync.di.GShockRepository
import org.avmedia.gshockGoogleSync.pairing.CompanionDeviceCoordinator
import org.avmedia.gshockGoogleSync.scratchpad.AlarmNameStorage
import org.avmedia.gshockGoogleSync.scratchpad.EventStorage
import org.avmedia.gshockGoogleSync.scratchpad.TimeSettingsStorage
import org.avmedia.gshockGoogleSync.session.SessionManager
import org.avmedia.gshockGoogleSync.ui.actions.WatchTimeUpdater
import org.avmedia.gshockGoogleSync.ui.alarms.AlarmViewModel
import org.avmedia.gshockGoogleSync.ui.common.IWatchFeatureManager
import org.avmedia.gshockGoogleSync.ui.events.CalendarEvents
import org.avmedia.gshockGoogleSync.ui.events.EventViewModel
import org.avmedia.gshockGoogleSync.ui.others.PreConnectionViewModel
import org.avmedia.gshockGoogleSync.ui.settings.SettingsViewModel
import org.avmedia.gshockGoogleSync.ui.time.TimeAction
import org.avmedia.gshockGoogleSync.ui.time.TimeViewModel
import org.avmedia.gshockGoogleSync.voice.VoiceCommandManager
import org.avmedia.gshockGoogleSync.voice.VoiceDispatcher
import org.avmedia.gshockGoogleSync.voice.VoiceSpeechFeedback
import org.avmedia.gshockapi.ProgressEvents
import org.avmedia.gshockapi.model.Alarm
import org.avmedia.gshockapi.model.Settings
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/**
 * Red-Green regression tests for Phase 1.5 ViewModel & timing fixes
 * (commit fb679177, compared against pre-fix 180ea9e6).
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class Phase15ViewModelRegressionTest {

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

    private fun <T : androidx.lifecycle.ViewModel> track(key: String, vm: T): T {
        viewModelStore.put(key, vm)
        return vm
    }

    @Test
    fun ensureMinBusyDuration_clampsNegativeElapsedFromBackwardClockJump() = runTest {
        val futureStartMs = maxOf(System.currentTimeMillis(), System.nanoTime() / 1_000_000L) + 60_000L
        ensureMinBusyDuration(startMs = futureStartMs, minDurationMs = 50L)
        assertTrue(
            "Expected delay <= 50ms when startMs is in the future, got ${testScheduler.currentTime}ms",
            testScheduler.currentTime <= 50L,
        )
    }

    @Test
    fun preConnectionViewModel_hidePreparingClearsIsPairing() = runTest(testDispatcher) {
        val api = mockk<GShockRepository>(relaxed = true)
        val vm = track(
            "preConn",
            PreConnectionViewModel(
                api = api,
                sessionManager = SessionManager(api),
                companionDeviceCoordinator = mockk<CompanionDeviceCoordinator>(relaxed = true),
                appContext = appContext,
            ),
        )
        advanceUntilIdle()

        vm.setPairing(true)
        assertTrue(vm.isPairing.value)

        vm.hidePreparing()
        assertFalse("hidePreparing() must clear isPairing", vm.isPairing.value)
    }

    @Test
    fun eventViewModel_toggleManualModeWithSameValueDoesNotReload() = runTest(testDispatcher) {
        val api = mockk<GShockRepository>(relaxed = true)
        val calendarEvents = mockk<CalendarEvents>(relaxed = true) {
            coEvery { getEventsFromCalendar() } returns arrayListOf()
        }
        val eventStorage = mockk<EventStorage>(relaxed = true) {
            every { isManualMode() } returns false
        }
        val vm = track(
            "eventsSame",
            EventViewModel(
                api = api,
                calendarEvents = calendarEvents,
                eventStorage = eventStorage,
                actionContainer = mockk<ActionContainer>(relaxed = true),
                sessionManager = SessionManager(api),
                appContext = appContext,
            ),
        )
        val initDeadline = System.currentTimeMillis() + 2_000L
        while (System.currentTimeMillis() < initDeadline) {
            testScheduler.runCurrent()
            if (!vm.isLoading.value) break
            Thread.sleep(15L)
        }
        assertFalse("Initial calendar load should complete", vm.isLoading.value)

        coVerify(exactly = 1) { calendarEvents.getEventsFromCalendar() }
        coVerify(exactly = 0) { eventStorage.save() }

        vm.toggleManualMode(false)
        advanceUntilIdle()

        coVerify(exactly = 1) { calendarEvents.getEventsFromCalendar() }
        coVerify(exactly = 0) { eventStorage.save() }
    }

    @Test
    fun eventViewModel_isLoadingRemainsTrueWhileCalendarQueryRunsOnIo() = runTest(testDispatcher) {
        val started = CountDownLatch(1)
        val release = CountDownLatch(1)
        val api = mockk<GShockRepository>(relaxed = true)
        val calendarEvents = mockk<CalendarEvents>(relaxed = true) {
            every { getEventsFromCalendar() } answers {
                started.countDown()
                release.await(2, TimeUnit.SECONDS)
                arrayListOf()
            }
        }
        val eventStorage = mockk<EventStorage>(relaxed = true) {
            every { isManualMode() } returns false
        }
        val vm = track(
            "eventsLoadingIo",
            EventViewModel(
                api = api,
                calendarEvents = calendarEvents,
                eventStorage = eventStorage,
                actionContainer = mockk<ActionContainer>(relaxed = true),
                sessionManager = SessionManager(api),
                appContext = appContext,
            ),
        )
        testScheduler.runCurrent()
        assertTrue("Expected calendar query to start on Dispatchers.IO", started.await(2, TimeUnit.SECONDS))
        assertTrue("Expected isLoading == true while calendar query is blocked on IO", vm.isLoading.value)

        release.countDown()
        val deadline = System.currentTimeMillis() + 2_000L
        while (System.currentTimeMillis() < deadline) {
            testScheduler.runCurrent()
            if (!vm.isLoading.value) break
            Thread.sleep(15L)
        }
        assertFalse("Expected isLoading == false after calendar query finishes", vm.isLoading.value)
    }

    @Test
    fun eventViewModel_refreshStateFailureClearsIsLoading() = runTest(testDispatcher) {
        val api = mockk<GShockRepository>(relaxed = true)
        val eventStorage = mockk<EventStorage>(relaxed = true) {
            every { isManualMode() } returns false
            coEvery { load() } throws RuntimeException("disk failure")
        }
        val vm = track(
            "eventsFail",
            EventViewModel(
                api = api,
                calendarEvents = mockk<CalendarEvents>(relaxed = true),
                eventStorage = eventStorage,
                actionContainer = mockk<ActionContainer>(relaxed = true),
                sessionManager = SessionManager(api),
                appContext = appContext,
            ),
        )
        advanceUntilIdle()

        assertFalse("isLoading must be cleared when refreshState fails", vm.isLoading.value)
    }

    @Test
    fun alarmViewModel_sendAlarmsToWatchSetsSendingSynchronouslyAndBlocksDoubleTap() = runTest(testDispatcher) {
        val api = mockk<GShockRepository>(relaxed = true) {
            coEvery { getAlarms() } returns arrayListOf(Alarm(hour = 7, minute = 0, enabled = true, name = "Wake"))
            coEvery { getSettings() } returns Settings()
        }
        val featureManager = mockk<IWatchFeatureManager>(relaxed = true) {
            every { getAlarmCount() } returns 1
            every { isFeatureSupported("alarms.chime") } returns false
        }
        val setAlarmAction = mockk<ActionContainer.SetAlarmAction>(relaxed = true) {
            every { shouldRun(any()) } returns true
            coEvery { runWithAlarms(any(), any(), any()) } returns true
        }
        val actionContainer = mockk<ActionContainer>(relaxed = true) {
            every { getAction(ActionContainer.SetAlarmAction::class.java) } returns setAlarmAction
        }

        val vm = track(
            "alarmWatch",
            AlarmViewModel(
                api = api,
                alarmNameStorage = mockk<AlarmNameStorage>(relaxed = true),
                watchFeatureManager = featureManager,
                actionContainer = actionContainer,
                sessionManager = SessionManager(api),
                appContext = appContext,
            ),
        )
        advanceUntilIdle()

        vm.sendAlarmsToWatch()
        assertTrue("isSendingToWatch must be true synchronously", vm.isSendingToWatch.value)

        vm.sendAlarmsToWatch()
        advanceUntilIdle()

        coVerify(exactly = 1) { setAlarmAction.runWithAlarms(any(), any(), any()) }
    }

    @Test
    fun alarmViewModel_sendAlarmsToPhoneSetsSendingSynchronously() = runTest(testDispatcher) {
        val api = mockk<GShockRepository>(relaxed = true) {
            coEvery { getAlarms() } returns arrayListOf(Alarm(hour = 7, minute = 0, enabled = true, name = "Wake"))
        }
        val featureManager = mockk<IWatchFeatureManager>(relaxed = true) {
            every { getAlarmCount() } returns 1
            every { isFeatureSupported("alarms.chime") } returns false
        }

        val vm = track(
            "alarmPhone",
            AlarmViewModel(
                api = api,
                alarmNameStorage = mockk<AlarmNameStorage>(relaxed = true),
                watchFeatureManager = featureManager,
                actionContainer = mockk<ActionContainer>(relaxed = true),
                sessionManager = SessionManager(api),
                appContext = appContext,
            ),
        )
        advanceUntilIdle()

        vm.sendAlarmsToPhone()
        assertTrue("isSendingToPhone must be true synchronously", vm.isSendingToPhone.value)
        advanceUntilIdle()
    }

    @Test
    fun timeViewModel_updateTimerSetsSendingSynchronously() = runTest(testDispatcher) {
        val api = mockk<GShockRepository>(relaxed = true)
        val setTimerAction = mockk<ActionContainer.SetTimerAction>(relaxed = true) {
            every { shouldRun(any()) } returns true
            coEvery { runWithTimer(any(), any()) } returns true
        }
        val actionContainer = mockk<ActionContainer>(relaxed = true) {
            every { getAction(ActionContainer.SetTimerAction::class.java) } returns setTimerAction
        }

        val vm = track(
            "time",
            TimeViewModel(
                api = api,
                timeSettingsStorage = mockk<TimeSettingsStorage>(relaxed = true),
                watchTimeUpdater = mockk<WatchTimeUpdater>(relaxed = true),
                watchFeatureManager = mockk<IWatchFeatureManager>(relaxed = true),
                voiceCommandManager = mockk<VoiceCommandManager>(relaxed = true),
                voiceDispatcher = mockk<VoiceDispatcher>(relaxed = true),
                voiceSpeechFeedback = mockk<VoiceSpeechFeedback>(relaxed = true),
                actionContainer = actionContainer,
                sessionManager = SessionManager(api),
                appContext = appContext,
            ),
        )
        advanceUntilIdle()

        vm.onAction(TimeAction.UpdateTimer(300))
        assertTrue("isSendingTimer must be true synchronously", vm.state.value.isSendingTimer)
        advanceUntilIdle()
    }

    @Test
    fun settingsViewModel_settingsUpdatedPayloadAppliesWhileSendingWithoutLoadingFlash() = runTest(testDispatcher) {
        val api = mockk<GShockRepository>(relaxed = true) {
            coEvery { getSettings() } returns Settings().apply { autoLight = false }
        }
        val featureManager = mockk<IWatchFeatureManager>(relaxed = true) {
            every { isFeatureSupported(any()) } returns true
        }
        val deferred = CompletableDeferred<Boolean>()
        val setSettingsAction = mockk<ActionContainer.SetSettingsAction>(relaxed = true) {
            every { shouldRun(any()) } returns true
            coEvery { runWithSettings(any(), any()) } coAnswers { deferred.await() }
        }
        val actionContainer = mockk<ActionContainer>(relaxed = true) {
            every { getAction(ActionContainer.SetSettingsAction::class.java) } returns setSettingsAction
        }

        val vm = track(
            "settings",
            SettingsViewModel(
                api = api,
                watchFeatureManager = featureManager,
                appContext = appContext,
                actionContainer = actionContainer,
                sessionManager = SessionManager(api),
            ),
        )

        // Wait for initial Dispatchers.Default load to complete
        val initDeadline = System.currentTimeMillis() + 3_000L
        while (System.currentTimeMillis() < initDeadline) {
            testScheduler.runCurrent()
            if (!vm.isLoading.value) break
            Thread.sleep(20L)
        }
        assertFalse("Initial load should finish", vm.isLoading.value)
        assertFalse(vm.getSetting(SettingsViewModel.Light::class.java).autoLight)

        vm.sendToWatch()
        testScheduler.runCurrent()
        assertTrue("Expected isSending == true while deferred is incomplete", vm.isSending.value)

        // Emit SettingsUpdated with fresh payload while sendToWatch is in flight
        ProgressEvents.onNext("SettingsUpdated", Settings().apply { autoLight = true })

        var sawLoadingFlash = false
        val applyDeadline = System.currentTimeMillis() + 2_000L
        while (System.currentTimeMillis() < applyDeadline) {
            testScheduler.runCurrent()
            if (vm.isLoading.value) sawLoadingFlash = true
            if (vm.getSetting(SettingsViewModel.Light::class.java).autoLight) break
            Thread.sleep(20L)
        }

        try {
            assertTrue(
                "Expected SettingsUpdated payload (autoLight=true) to be applied even while isSending==true",
                vm.getSetting(SettingsViewModel.Light::class.java).autoLight,
            )
            assertFalse("Expected quiet apply without flashing isLoading=true", sawLoadingFlash)
        } finally {
            deferred.complete(true)
            advanceUntilIdle()
        }
        assertEquals(true, vm.getSetting(SettingsViewModel.Light::class.java).autoLight)
    }
}
