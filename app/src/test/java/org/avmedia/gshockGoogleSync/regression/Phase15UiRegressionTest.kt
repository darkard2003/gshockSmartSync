package org.avmedia.gshockGoogleSync.regression

import android.Manifest
import android.app.Activity
import android.app.Application
import android.bluetooth.BluetoothDevice
import android.companion.CompanionDeviceManager
import android.content.BroadcastReceiver
import android.content.ContextWrapper
import android.content.Intent
import android.content.IntentFilter
import android.content.IntentSender
import android.os.Handler
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.result.ActivityResult
import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.activity.result.contract.ActivityResultContract
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityOptionsCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ApplicationProvider
import dagger.hilt.android.internal.lifecycle.HiltViewModelFactory
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import io.mockk.verify
import kotlinx.coroutines.flow.MutableStateFlow
import org.avmedia.gshockGoogleSync.ActionContainer
import org.avmedia.gshockGoogleSync.PermissionGateScreen
import org.avmedia.gshockGoogleSync.plugins.PluginsViewModel
import org.avmedia.gshockGoogleSync.theme.GShockSmartSyncTheme
import org.avmedia.gshockGoogleSync.theme.LightSemanticColors
import org.avmedia.gshockGoogleSync.ui.actions.PhotoViewContent
import org.avmedia.gshockGoogleSync.ui.actions.SeparatorView
import org.avmedia.gshockGoogleSync.ui.common.BusyLockContainer
import org.avmedia.gshockGoogleSync.ui.common.IWatchFeatureManager
import org.avmedia.gshockGoogleSync.ui.common.InfoButton
import org.avmedia.gshockGoogleSync.ui.common.LocalWatchFeatureManager
import org.avmedia.gshockGoogleSync.ui.common.ValueChip
import org.avmedia.gshockGoogleSync.ui.health.HealthContent
import org.avmedia.gshockGoogleSync.ui.health.HealthState
import org.avmedia.gshockGoogleSync.ui.others.PreConnectionScreen
import org.avmedia.gshockGoogleSync.ui.others.PreConnectionViewModel
import org.avmedia.gshockGoogleSync.ui.others.RunActionsOverlay
import org.avmedia.gshockGoogleSync.ui.time.TimeAction
import org.avmedia.gshockGoogleSync.ui.time.TimeContent
import org.avmedia.gshockGoogleSync.ui.time.TimeState
import org.avmedia.gshockGoogleSync.ui.time.WatchNameView
import org.avmedia.gshockapi.ICDPDelegate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/**
 * Red-Green regression tests for Phase 1.5 UI, pairing, overlay, and contrast fixes
 * (commit fb679177, compared against pre-fix 180ea9e6).
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w412dp-h915dp-420dpi")
class Phase15UiRegressionTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun preConnectionScreen_registersBondReceiverAsExportedForAndroid13Plus() {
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

            var recordedFlags: Int? = null
            val spyingContext = object : ContextWrapper(rule.activity) {
                override fun registerReceiver(
                    receiver: BroadcastReceiver?,
                    filter: IntentFilter?,
                    flags: Int,
                ): Intent? {
                    if (filter?.hasAction(BluetoothDevice.ACTION_BOND_STATE_CHANGED) == true) {
                        recordedFlags = flags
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
                        recordedFlags = flags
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

            val flags = recordedFlags
            assertNotNull("Expected ACTION_BOND_STATE_CHANGED registerReceiver flags to be captured", flags)
            assertTrue(
                "Bond receiver must use RECEIVER_EXPORTED (flags=$flags)",
                (flags!! and ContextCompat.RECEIVER_EXPORTED) != 0,
            )
            assertEquals(
                "Bond receiver must not use RECEIVER_NOT_EXPORTED (flags=$flags)",
                0,
                flags and ContextCompat.RECEIVER_NOT_EXPORTED,
            )
        } finally {
            unmockkStatic(HiltViewModelFactory::class)
        }
    }

    @Test
    fun preConnectionScreen_createBondFalseDoesNotStickInPairingState() {
        val fakePluginsVm = mockk<PluginsViewModel>(relaxed = true)
        val fakeFactory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = fakePluginsVm as T
        }
        mockkStatic(HiltViewModelFactory::class)
        every { HiltViewModelFactory.createInternal(any(), any()) } returns fakeFactory

        try {
            val triggerFlow = MutableStateFlow(true)
            val vm = mockk<PreConnectionViewModel>(relaxed = true) {
                every { watchName } returns MutableStateFlow("No Watch")
                every { triggerPairing } returns triggerFlow
                every { pairedDevices } returns MutableStateFlow(emptyList())
                every { showPreparing } returns MutableStateFlow(false)
                every { isPairing } returns MutableStateFlow(false)
                every { onPairingTriggered() } answers { triggerFlow.value = false }
                every { associate(any(), any()) } answers {
                    secondArg<ICDPDelegate>().onChooserReady(mockk<IntentSender>(relaxed = true))
                }
            }

            val btDevice = mockk<BluetoothDevice>(relaxed = true) {
                every { address } returns "11:22:33:44:55:66"
                every { name } returns "CASIO GA-B2100"
                every { bondState } returns BluetoothDevice.BOND_NONE
                every { createBond() } returns false
            }
            val resultIntent = mockk<Intent>(relaxed = true) {
                every {
                    getParcelableExtra(CompanionDeviceManager.EXTRA_DEVICE, BluetoothDevice::class.java)
                } returns btDevice
                @Suppress("DEPRECATION")
                every {
                    getParcelableExtra<BluetoothDevice>(CompanionDeviceManager.EXTRA_DEVICE)
                } returns btDevice
            }

            val owner = object : ActivityResultRegistryOwner {
                override val activityResultRegistry = object : ActivityResultRegistry() {
                    override fun <I, O> onLaunch(
                        requestCode: Int,
                        contract: ActivityResultContract<I, O>,
                        input: I,
                        options: ActivityOptionsCompat?,
                    ) {
                        dispatchResult(requestCode, ActivityResult(Activity.RESULT_OK, resultIntent))
                    }
                }
            }

            rule.setContent {
                CompositionLocalProvider(LocalActivityResultRegistryOwner provides owner) {
                    GShockSmartSyncTheme {
                        PreConnectionScreen(ptrConnectionViewModel = vm)
                    }
                }
            }
            rule.waitForIdle()

            verify(exactly = 0) { vm.setPairing(true) }
        } finally {
            unmockkStatic(HiltViewModelFactory::class)
        }
    }

    @Test
    fun runActionsOverlay_blocksClicksOnScrimAndSheet() {
        var clicks = 0
        rule.setContent {
            GShockSmartSyncTheme {
                Box(modifier = Modifier.fillMaxSize()) {
                    Button(
                        onClick = { clicks++ },
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        Text("Underneath")
                    }
                    RunActionsOverlay(
                        actionNamesText = "→ Set Time",
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
        rule.waitForIdle()

        val rootBounds = rule.onNodeWithText("Underneath").getBoundsInRoot()
        val heightPx = with(rule.density) { (rootBounds.bottom - rootBounds.top).toPx() }
        rule.onNodeWithText("Underneath").performTouchInput {
            click(Offset(centerX, 40f))
            click(Offset(centerX, heightPx - 40f))
        }
        rule.waitForIdle()

        assertEquals("Clicks must be consumed by RunActionsOverlay scrim and sheet", 0, clicks)
    }

    @Test
    fun busyLockContainer_clearsExistingFocusAndExposesSyncingDescription() {
        var locked by mutableStateOf(false)
        var focused = false
        val focusRequester = FocusRequester()

        rule.setContent {
            GShockSmartSyncTheme {
                BusyLockContainer(locked = locked) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .focusRequester(focusRequester)
                            .onFocusChanged { focused = it.isFocused }
                            .focusable()
                    )
                }
            }
        }
        rule.runOnIdle { focusRequester.requestFocus() }
        rule.waitForIdle()
        assertTrue("Expected child to gain focus while unlocked", focused)

        rule.runOnUiThread { locked = true }
        rule.waitForIdle()

        assertFalse("Expected BusyLockContainer to clear focus when locked", focused)
        rule.onNodeWithContentDescription("Syncing with watch").assertExists()
    }

    @Test
    fun infoButton_meets48dpMinimumTouchTargetAndUsesDialogTitle() {
        rule.setContent {
            GShockSmartSyncTheme {
                InfoButton(infoText = "Help text", dialogTitle = "Voice Help")
            }
        }

        val node = rule.onNodeWithContentDescription("Voice Help")
        node.assertExists()
        val bounds = node.getBoundsInRoot()
        val width = bounds.right - bounds.left
        val height = bounds.bottom - bounds.top
        assertTrue("Expected InfoButton width >= 48.dp, got $width", width >= 48.dp)
        assertTrue("Expected InfoButton height >= 48.dp, got $height", height >= 48.dp)
    }

    @Test
    fun valueChip_exposesButtonRole() {
        rule.setContent {
            GShockSmartSyncTheme {
                ValueChip(text = "12:00", onClick = {})
            }
        }

        rule.onNode(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
            .assertExists()
    }

    @Test
    fun valueChip_keepsTrailingIconVisibleWithLongText() {
        rule.setContent {
            GShockSmartSyncTheme {
                Box(modifier = Modifier.width(120.dp)) {
                    ValueChip(
                        text = "VeryLongPhoneNumber1234567890",
                        onClick = {},
                        trailingIcon = Icons.Rounded.Edit,
                    )
                }
            }
        }
        rule.waitForIdle()

        val textBounds = rule.onNodeWithText(
            "VeryLongPhoneNumber1234567890",
            useUnmergedTree = true,
        ).getBoundsInRoot()
        assertTrue(
            "Expected long text to leave space for trailing icon (right <= 100.dp), got ${textBounds.right}",
            textBounds.right <= 100.dp,
        )
    }

    @Test
    fun permissionGateScreen_doesNotFlashDeniedCardBeforePromptResult() {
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
        rule.onAllNodesWithText("Grant Permission").assertCountEquals(0)

        rule.runOnUiThread {
            registry.dispatchResult(pendingRequestCode!!, mapOf(perm to false))
        }
        rule.waitForIdle()

        rule.onNodeWithText("Grant Permission").assertIsDisplayed()
    }

    @Test
    fun permissionGateScreen_smallViewportAllowsScrollingToOpenSettings() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val perm = Manifest.permission.READ_CALENDAR
        Shadows.shadowOf(app).denyPermissions(perm)

        val owner = object : ActivityResultRegistryOwner {
            override val activityResultRegistry = object : ActivityResultRegistry() {
                override fun <I, O> onLaunch(
                    requestCode: Int,
                    contract: ActivityResultContract<I, O>,
                    input: I,
                    options: ActivityOptionsCompat?,
                ) {
                    dispatchResult(requestCode, mapOf(perm to false))
                }
            }
        }

        rule.setContent {
            CompositionLocalProvider(LocalActivityResultRegistryOwner provides owner) {
                GShockSmartSyncTheme {
                    Box(modifier = Modifier.width(360.dp).height(240.dp)) {
                        PermissionGateScreen(
                            requiredPermissions = listOf(perm),
                            title = "Calendar",
                            rationale = "Needed to sync calendar reminders with your watch.",
                        ) {
                            Text("Protected Content")
                        }
                    }
                }
            }
        }
        rule.waitForIdle()

        rule.onNodeWithText("Open App Settings").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun timeContent_keepsControlsInteractiveDuringBackgroundReadButLocksOnWrite() {
        val fakeFeatures = object : IWatchFeatureManager {
            override fun isFeatureSupported(featureId: String): Boolean = true
            override fun isCardSupported(cardId: String): Boolean = true
            override fun getString(featureId: String): String? = null
            override fun getWatchName(): String = "CASIO GA-B2100"
            override fun getAlarmCount(): Int = 5
        }
        var state by mutableStateOf(
            TimeState(updating = true, isSendingTime = false, isSendingTimer = false)
        )
        val actions = mutableListOf<TimeAction>()

        rule.setContent {
            CompositionLocalProvider(LocalWatchFeatureManager provides fakeFeatures) {
                GShockSmartSyncTheme {
                    TimeContent(
                        state = state,
                        isTimerModified = false,
                        statusBadge = "Updating",
                        onOpenWatchList = {},
                        onAction = { actions += it },
                    )
                }
            }
        }
        rule.waitForIdle()

        rule.onAllNodesWithText("Send to Watch")[0].performClick()
        assertTrue(
            "Expected TimeAction.SendTimeToWatch to fire during background read (updating=true)",
            TimeAction.SendTimeToWatch in actions,
        )

        rule.runOnUiThread {
            state = state.copy(updating = false, isSendingTime = true)
        }
        rule.waitForIdle()

        rule.onAllNodesWithText("Send to Watch").assertCountEquals(0)
    }

    @Test
    fun watchNameView_hidesBatteryPillWhenFeatureUnsupported() {
        val fakeFeatures = object : IWatchFeatureManager {
            override fun isFeatureSupported(featureId: String): Boolean = when (featureId) {
                "time.battery" -> false
                "time.temperature" -> true
                else -> false
            }

            override fun isCardSupported(cardId: String): Boolean = cardId == "battery_temperature_card"
            override fun getString(featureId: String): String? = null
            override fun getWatchName(): String = "CASIO GA-B2100"
            override fun getAlarmCount(): Int = 5
        }

        rule.setContent {
            CompositionLocalProvider(LocalWatchFeatureManager provides fakeFeatures) {
                GShockSmartSyncTheme {
                    Box(modifier = Modifier.width(360.dp)) {
                        WatchNameView(
                            watchName = "CASIO GA-B2100",
                            homeTime = "NYC",
                            batteryLevel = 77,
                            temperature = 24,
                            isVoiceCommandSupported = false,
                            isVoiceVerbose = false,
                            isListening = false,
                            onSetVoiceVerbose = {},
                            onStartVoiceCommand = {},
                        )
                    }
                }
            }
        }
        rule.waitForIdle()

        rule.onAllNodesWithText("77", substring = true).assertCountEquals(0)
        val tempNode = rule.onNode(hasText("24", substring = true) or hasText("—"))
        val bounds = tempNode.getBoundsInRoot()
        assertTrue(
            "Expected temperature pill centered across full width (left < 180.dp), not pushed right by empty battery pill, got $bounds",
            bounds.left < 180.dp,
        )
    }

    @Test
    fun photoViewContent_keepsCameraSelectorEnabledWhenActionDisabled() {
        var selected: ActionContainer.CameraOrientation? = null
        rule.setContent {
            GShockSmartSyncTheme {
                PhotoViewContent(
                    isEnabled = false,
                    cameraOrientation = ActionContainer.CameraOrientation.BACK,
                    onEnabledChange = {},
                    onOrientationChange = { selected = it },
                )
            }
        }
        rule.waitForIdle()

        rule.onNodeWithText("Front Cam").performClick()
        assertEquals(ActionContainer.CameraOrientation.FRONT, selected)
    }

    @Test
    fun healthContent_hidesTopSyncProgressBarWhileWaitingForLifeLog() {
        rule.setContent {
            GShockSmartSyncTheme {
                HealthContent(
                    state = HealthState(lifeLogLoading = true),
                    isH5600 = true,
                    waitingForLifeLog = true,
                )
            }
        }
        rule.waitForIdle()

        rule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo))
            .assertCountEquals(1)
    }

    @Test
    @Config(qualifiers = "ja-w412dp-h915dp-420dpi")
    fun separatorView_stripsFullWidthColonInJapaneseLocale() {
        rule.setContent {
            GShockSmartSyncTheme {
                SeparatorView()
            }
        }
        rule.onNodeWithText("緊急アクション").assertExists()
    }

    @Test
    @Config(qualifiers = "fr-w412dp-h915dp-420dpi")
    fun separatorView_stripsSpacedColonInFrenchLocale() {
        rule.setContent {
            GShockSmartSyncTheme {
                SeparatorView()
            }
        }
        rule.onNodeWithText("Actions d'urgence").assertExists()
    }

    @Test
    fun lightSemanticColors_meetWcagContrastOnChipAndCardSurfaces() {
        val warnOnWhite = contrastRatio(LightSemanticColors.batteryWarn, Color.White)
        val lowOnChip = contrastRatio(LightSemanticColors.batteryLow, LightSemanticColors.telemetryChipContainer)
        val connectedOnWhite = contrastRatio(LightSemanticColors.connectedDot, Color.White)
        val warnOnChip = contrastRatio(LightSemanticColors.batteryWarn, LightSemanticColors.telemetryChipContainer)

        assertTrue("batteryWarn on white must be >= 4.5 (got $warnOnWhite)", warnOnWhite >= 4.5)
        assertTrue("batteryLow on chip must be >= 4.5 (got $lowOnChip)", lowOnChip >= 4.5)
        assertTrue("connectedDot on white must be >= 4.5 (got $connectedOnWhite)", connectedOnWhite >= 4.5)
        assertTrue("batteryWarn on chip must be >= 3.0 (got $warnOnChip)", warnOnChip >= 3.0)
    }

    private fun relativeLuminance(color: Color): Double {
        fun linear(channel: Float): Double {
            val c = channel.toDouble()
            return if (c <= 0.03928) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * linear(color.red) + 0.7152 * linear(color.green) + 0.0722 * linear(color.blue)
    }

    private fun contrastRatio(a: Color, b: Color): Double {
        val la = relativeLuminance(a)
        val lb = relativeLuminance(b)
        return (max(la, lb) + 0.05) / (min(la, lb) + 0.05)
    }
}
