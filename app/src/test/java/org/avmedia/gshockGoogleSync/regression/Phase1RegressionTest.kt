package org.avmedia.gshockGoogleSync.regression

import android.Manifest
import android.app.Application
import android.bluetooth.BluetoothDevice
import android.content.BroadcastReceiver
import android.content.ContextWrapper
import android.content.Intent
import android.content.IntentFilter
import android.os.Handler
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.activity.result.contract.ActivityResultContract
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityOptionsCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ApplicationProvider
import dagger.hilt.android.internal.lifecycle.HiltViewModelFactory
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import io.mockk.verify
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import org.avmedia.gshockGoogleSync.PermissionGateScreen
import org.avmedia.gshockGoogleSync.plugins.PluginsViewModel
import org.avmedia.gshockGoogleSync.theme.GShockSmartSyncTheme
import org.avmedia.gshockGoogleSync.ui.alarms.AlarmChimeSwitch
import org.avmedia.gshockGoogleSync.ui.alarms.AlarmViewModel
import org.avmedia.gshockGoogleSync.ui.alarms.AlarmsScreen
import org.avmedia.gshockGoogleSync.ui.common.BusyLockContainer
import org.avmedia.gshockGoogleSync.ui.common.SoundTogglePill
import org.avmedia.gshockGoogleSync.ui.others.PreConnectionScreen
import org.avmedia.gshockGoogleSync.ui.others.PreConnectionViewModel
import org.avmedia.gshockGoogleSync.ui.time.TimerView
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowDialog
import org.robolectric.shadows.ShadowLooper

/**
 * Red-Green regression tests for Phase 1 fixes (commit 180ea9e6, compared against pre-fix 62e5ef1f).
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w412dp-h915dp-420dpi")
class Phase1RegressionTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun alarmsScreen_collectsViewModelEventsAndDisplaysSnackbar() {
        val eventsFlow = MutableSharedFlow<String>(extraBufferCapacity = 1)
        val vm = mockk<AlarmViewModel>(relaxed = true) {
            every { alarms } returns MutableStateFlow(emptyList())
            every { isModified } returns MutableStateFlow(false)
            every { isLoading } returns MutableStateFlow(false)
            every { isSendingToWatch } returns MutableStateFlow(false)
            every { isSendingToPhone } returns MutableStateFlow(false)
            every { events } returns eventsFlow
        }

        rule.setContent {
            GShockSmartSyncTheme {
                AlarmsScreen(alarmViewModel = vm)
            }
        }
        rule.waitForIdle()

        assertTrue(
            "AlarmsScreen must actively collect AlarmViewModel.events",
            eventsFlow.subscriptionCount.value >= 1,
        )

        assertTrue(eventsFlow.tryEmit("Alarm save failed"))
        rule.mainClock.advanceTimeBy(1_000L)
        rule.waitForIdle()

        rule.onNodeWithText("Alarm save failed").assertIsDisplayed()
    }

    @Test
    fun alarmChimeSwitch_disablesSwitchSemanticsWhenDisabled() {
        rule.setContent {
            GShockSmartSyncTheme {
                AlarmChimeSwitch(isChecked = false, enabled = false, onUpdate = {})
            }
        }

        rule.onNode(isToggleable()).assertIsNotEnabled()
    }

    @Test
    fun busyLockContainer_clearsChildSemanticsAndBlocksClicksWhenLocked() {
        var clicks = 0
        rule.setContent {
            GShockSmartSyncTheme {
                BusyLockContainer(locked = true) {
                    Button(onClick = { clicks++ }) {
                        Text("Action")
                    }
                }
            }
        }
        rule.waitForIdle()

        rule.onAllNodesWithText("Action").assertCountEquals(0)
        assertEquals(0, clicks)
    }

    @Test
    fun iconTogglePill_meets48dpMinimumTouchTarget() {
        rule.setContent {
            GShockSmartSyncTheme {
                SoundTogglePill(checked = true, onCheckedChange = {}, contentDescription = "Sound")
            }
        }

        val bounds = rule.onNode(isToggleable()).getBoundsInRoot()
        val width = bounds.right - bounds.left
        val height = bounds.bottom - bounds.top
        assertTrue("Expected SoundTogglePill width >= 48.dp, got $width", width >= 48.dp)
        assertTrue("Expected SoundTogglePill height >= 48.dp, got $height", height >= 48.dp)
    }

    @Test
    fun permissionGateScreen_emptyResultMapDoesNotBypassGate() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val perm = Manifest.permission.READ_CALENDAR
        Shadows.shadowOf(app).denyPermissions(perm)

        var pendingRequestCode: Int? = null
        lateinit var registry: ActivityResultRegistry
        registry = object : ActivityResultRegistry() {
            override fun <I, O> onLaunch(
                requestCode: Int,
                contract: ActivityResultContract<I, O>,
                input: I,
                options: ActivityOptionsCompat?,
            ) {
                pendingRequestCode = requestCode
            }
        }
        val owner = object : ActivityResultRegistryOwner {
            override val activityResultRegistry = registry
        }

        rule.setContent {
            CompositionLocalProvider(LocalActivityResultRegistryOwner provides owner) {
                GShockSmartSyncTheme {
                    PermissionGateScreen(
                        requiredPermissions = listOf(perm),
                        title = "Calendar",
                        rationale = "Needed",
                    ) {
                        Text("Protected Content")
                    }
                }
            }
        }
        rule.waitForIdle()

        assertNotNull("Expected permission prompt to be launched", pendingRequestCode)
        rule.runOnUiThread {
            registry.dispatchResult(pendingRequestCode!!, emptyMap<String, Boolean>())
        }
        rule.waitForIdle()

        rule.onNodeWithText("Protected Content").assertDoesNotExist()
    }

    @Test
    fun timerView_openingPickerDoesNotCreateNestedDialog() {
        ShadowDialog.reset()
        rule.mainClock.autoAdvance = false
        rule.setContent {
            GShockSmartSyncTheme {
                TimerView(
                    timerSeconds = 300,
                    onSetTimer = { _, _, _ -> },
                    onUpdateTimer = {},
                )
            }
        }
        rule.mainClock.advanceTimeByFrame()
        ShadowLooper.idleMainLooper()

        rule.onNodeWithText("00:05:00").performClick()
        repeat(5) {
            rule.mainClock.advanceTimeByFrame()
            ShadowLooper.idleMainLooper()
        }

        assertEquals(
            "Expected exactly 1 Android Dialog window (no nested Dialog)",
            1,
            ShadowDialog.getShownDialogs().size,
        )
    }

    @Test
    fun preConnectionScreen_ignoresUnrelatedBluetoothBondBroadcast() {
        val fakePluginsVm = mockk<PluginsViewModel>(relaxed = true)
        val fakeFactory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = fakePluginsVm as T
        }
        mockkStatic(HiltViewModelFactory::class)
        every { HiltViewModelFactory.createInternal(any(), any()) } returns fakeFactory

        try {
            val vm = mockk<PreConnectionViewModel>(relaxed = true) {
                every { watchName } returns MutableStateFlow("No Watch")
                every { triggerPairing } returns MutableStateFlow(false)
                every { pairedDevices } returns MutableStateFlow(emptyList())
                every { showPreparing } returns MutableStateFlow(false)
                every { isPairing } returns MutableStateFlow(false)
            }

            var capturedReceiver: BroadcastReceiver? = null
            val spyingContext = object : ContextWrapper(rule.activity) {
                override fun registerReceiver(
                    receiver: BroadcastReceiver?,
                    filter: IntentFilter?,
                    flags: Int,
                ): Intent? {
                    if (filter?.hasAction(BluetoothDevice.ACTION_BOND_STATE_CHANGED) == true) {
                        capturedReceiver = receiver
                    }
                    return super.registerReceiver(receiver, filter, flags)
                }

                override fun registerReceiver(
                    receiver: BroadcastReceiver?,
                    filter: IntentFilter?,
                    broadcastPermission: String?,
                    scheduler: Handler?,
                    flags: Int,
                ): Intent? {
                    if (filter?.hasAction(BluetoothDevice.ACTION_BOND_STATE_CHANGED) == true) {
                        capturedReceiver = receiver
                    }
                    return super.registerReceiver(receiver, filter, broadcastPermission, scheduler, flags)
                }
            }

            rule.setContent {
                CompositionLocalProvider(LocalContext provides spyingContext) {
                    GShockSmartSyncTheme {
                        PreConnectionScreen(ptrConnectionViewModel = vm)
                    }
                }
            }
            rule.waitForIdle()

            val receiver = capturedReceiver
            assertNotNull("Expected PreConnectionScreen to register ACTION_BOND_STATE_CHANGED receiver", receiver)

            val unrelatedDevice = mockk<BluetoothDevice>(relaxed = true) {
                every { address } returns "AA:BB:CC:DD:EE:FF"
                every { name } returns "Headphones"
                every { bondState } returns BluetoothDevice.BOND_BONDED
            }
            val intent = mockk<Intent>(relaxed = true) {
                every { action } returns BluetoothDevice.ACTION_BOND_STATE_CHANGED
                every {
                    getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
                } returns unrelatedDevice
                @Suppress("DEPRECATION")
                every {
                    getParcelableExtra<BluetoothDevice>(BluetoothDevice.EXTRA_DEVICE)
                } returns unrelatedDevice
                every {
                    getIntExtra(BluetoothDevice.EXTRA_BOND_STATE, BluetoothDevice.BOND_NONE)
                } returns BluetoothDevice.BOND_BONDED
                every {
                    getIntExtra(BluetoothDevice.EXTRA_PREVIOUS_BOND_STATE, BluetoothDevice.BOND_NONE)
                } returns BluetoothDevice.BOND_BONDING
            }

            rule.runOnUiThread {
                receiver!!.onReceive(spyingContext, intent)
            }
            rule.waitForIdle()

            verify(exactly = 0) { vm.setDevice(any(), any()) }
        } finally {
            unmockkStatic(HiltViewModelFactory::class)
        }
    }
}
