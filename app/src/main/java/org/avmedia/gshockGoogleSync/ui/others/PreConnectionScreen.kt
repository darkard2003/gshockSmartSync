package org.avmedia.gshockGoogleSync.ui.others

import android.annotation.SuppressLint
import android.app.Activity
import android.bluetooth.BluetoothDevice
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.IntentSender
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.avmedia.gshockGoogleSync.BuildConfig
import org.avmedia.gshockGoogleSync.R
import org.avmedia.gshockGoogleSync.pairing.CompanionDeviceHelper
import org.avmedia.gshockGoogleSync.session.WatchList
import org.avmedia.gshockGoogleSync.session.WatchSwitch
import org.avmedia.gshockGoogleSync.ui.common.AppButton
import org.avmedia.gshockGoogleSync.ui.common.AppButtonStyle
import org.avmedia.gshockGoogleSync.ui.common.AppSnackbar
import org.avmedia.gshockGoogleSync.ui.common.BusyLockContainer
import org.avmedia.gshockGoogleSync.ui.common.InfoButton
import org.avmedia.gshockGoogleSync.ui.common.PreviewContainer
import org.avmedia.gshockGoogleSync.ui.common.ScreenTitle
import org.avmedia.gshockGoogleSync.ui.common.SyncProgressBar
import org.avmedia.gshockGoogleSync.ui.common.ThemePreviews
import org.avmedia.gshockapi.ICDPDelegate
import timber.log.Timber

private const val BOND_STATE_NONE = BluetoothDevice.BOND_NONE
private const val BOND_STATE_BONDING = BluetoothDevice.BOND_BONDING
private const val BOND_STATE_BONDED = BluetoothDevice.BOND_BONDED
private const val PAIRING_TIMEOUT_MS = 60000L

@SuppressLint("MissingPermission")
@Composable
fun PreConnectionScreen(
    ptrConnectionViewModel: PreConnectionViewModel = viewModel(),
    /** Set when the list is opened from the connected screens: the choice (a tap on the connected watch goes back to it). */
    watchSwitch: WatchSwitch? = null,
    isConnecting: Boolean = false,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val watchName by ptrConnectionViewModel.watchName.collectAsState()
    val triggerPairing by ptrConnectionViewModel.triggerPairing.collectAsState()
    val pairedDevices by ptrConnectionViewModel.pairedDevices.collectAsState()
    val showPreparing by ptrConnectionViewModel.showPreparing.collectAsState()
    val isPairing by ptrConnectionViewModel.isPairing.collectAsState()
    // Ensure plugin initialization continues cleanly from the start screen.
    @Suppress("UNUSED_VARIABLE")
    val pluginsVm: org.avmedia.gshockGoogleSync.plugins.PluginsViewModel =
        androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel()

    val timeoutJob = remember { mutableStateOf<Job?>(null) }
    val pendingBondAddress = remember { mutableStateOf<String?>(null) }
    val waitingForCdmPairing = remember { mutableStateOf(false) }

    val handleSuccessfulPairing = { device: BluetoothDevice ->
        timeoutJob.value?.cancel()
        pendingBondAddress.value = null
        waitingForCdmPairing.value = false
        val deviceLog: Map<String, String> = CompanionDeviceHelper.createDeviceLog(device)
        Timber.i("Pairing success detected: $deviceLog")

        val name = device.name ?: ""
        ptrConnectionViewModel.setDevice(device.address, name)
        ptrConnectionViewModel.setPairing(false)
        watchSwitch?.choose(device.address)
    }

    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context, intent: Intent) {
                if (BluetoothDevice.ACTION_BOND_STATE_CHANGED == intent.action) {
                    val device: BluetoothDevice? =
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            intent.getParcelableExtra(
                                BluetoothDevice.EXTRA_DEVICE,
                                BluetoothDevice::class.java
                            )
                        } else {
                            @Suppress("DEPRECATION")
                            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
                        }

                    val bondState = intent.getIntExtra(
                        BluetoothDevice.EXTRA_BOND_STATE,
                        BOND_STATE_NONE
                    )
                    val prevBondState = intent.getIntExtra(
                        BluetoothDevice.EXTRA_PREVIOUS_BOND_STATE,
                        BOND_STATE_NONE
                    )

                    val expectedAddress = pendingBondAddress.value
                    val matchesExpected =
                        (expectedAddress != null && device?.address.equals(expectedAddress, ignoreCase = true)) ||
                            (expectedAddress == null && waitingForCdmPairing.value)
                    if (device != null && matchesExpected) {
                        when (bondState) {
                            BOND_STATE_BONDING -> ptrConnectionViewModel.setPairing(true)
                            BOND_STATE_BONDED -> handleSuccessfulPairing(device)
                            BOND_STATE_NONE ->
                                if (prevBondState == BOND_STATE_BONDING) {
                                    timeoutJob.value?.cancel()
                                    pendingBondAddress.value = null
                                    waitingForCdmPairing.value = false
                                    ptrConnectionViewModel.setPairing(false)
                                    WatchList.pairingEnded()
                                }
                        }
                    }
                }
            }
        }

        val filter = IntentFilter(BluetoothDevice.ACTION_BOND_STATE_CHANGED)
        ContextCompat.registerReceiver(
            context,
            receiver,
            filter,
            ContextCompat.RECEIVER_EXPORTED,
        )

        onDispose {
            context.unregisterReceiver(receiver)
            timeoutJob.value?.cancel()
            pendingBondAddress.value = null
            waitingForCdmPairing.value = false
        }
    }

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val device = CompanionDeviceHelper.extractDevice(result.data)
            if (device != null) {
                if (device.bondState == BluetoothDevice.BOND_BONDED) {
                    handleSuccessfulPairing(device)
                } else {
                    val name = device.name ?: ""
                    ptrConnectionViewModel.setDevice(device.address, name)
                    watchSwitch?.choose(device.address)
                    Timber.i("Starting OS pairing (createBond) for ${device.address}")
                    pendingBondAddress.value = device.address?.uppercase()
                    val bondStarted = device.createBond()
                    Timber.i("OS pairing request for ${device.address} accepted=$bondStarted")

                    if (bondStarted || device.bondState == BluetoothDevice.BOND_BONDING) {
                        ptrConnectionViewModel.setPairing(true)
                        timeoutJob.value?.cancel()
                        timeoutJob.value = scope.launch {
                            delay(PAIRING_TIMEOUT_MS)
                            Timber.w("Pairing timed out")
                            pendingBondAddress.value = null
                            waitingForCdmPairing.value = false
                            ptrConnectionViewModel.setPairing(false)
                            WatchList.pairingEnded()
                        }
                    } else {
                        pendingBondAddress.value = null
                        waitingForCdmPairing.value = false
                        ptrConnectionViewModel.setPairing(false)
                        if (device.bondState == BluetoothDevice.BOND_NONE) {
                            WatchList.pairingEnded()
                        }
                    }
                }
            }
        } else {
            Timber.i("CDM Association cancelled by user")
            pendingBondAddress.value = null
            waitingForCdmPairing.value = false
            ptrConnectionViewModel.setPairing(false)
            WatchList.pairingEnded()
        }
    }

    PreparingPairingDialog(visible = showPreparing, ptrConnectionViewModel = ptrConnectionViewModel)

    LaunchedEffect(triggerPairing) {
        if (triggerPairing) {
            ptrConnectionViewModel.associate(
                context,
                object : ICDPDelegate {
                    override fun onChooserReady(chooserLauncher: IntentSender) {
                        waitingForCdmPairing.value = true
                        launcher.launch(IntentSenderRequest.Builder(chooserLauncher).build())
                        ptrConnectionViewModel.onPairingTriggered()
                    }

                    override fun onError(error: String) {
                        waitingForCdmPairing.value = false
                        AppSnackbar("Auto-pairing error: $error")
                        ptrConnectionViewModel.onPairingTriggered()
                    }
                }
            )
        }
    }

    PreConnectionContent(
        watchName = watchName,
        pairedDevices = pairedDevices,
        isConnecting = isConnecting,
        isPairing = isPairing,
        onDisassociate = { device ->
            ptrConnectionViewModel.disassociate(context, device.address)
        },
        onAllowConnection = { device, allow ->
            ptrConnectionViewModel.toggleAllowConnection(device.address, allow)
        },
        onAddWatch = {
            watchSwitch?.startPairing()
            ptrConnectionViewModel.associateWithUi(
                context,
                object : ICDPDelegate {
                    override fun onChooserReady(chooserLauncher: IntentSender) {
                        waitingForCdmPairing.value = true
                        launcher.launch(IntentSenderRequest.Builder(chooserLauncher).build())
                    }

                    override fun onError(error: String) {
                        waitingForCdmPairing.value = false
                        Timber.i(error)
                        WatchList.pairingEnded()
                    }
                }
            )
        },
        bannerSlot = {
            // Phone notifications cannot arrive while Android's notification access is off.
            org.avmedia.gshockGoogleSync.ui.settings.NotificationAccessBanner(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )
        },
    )
}

@Composable
internal fun PreConnectionContent(
    watchName: String,
    pairedDevices: List<PreConnectionViewModel.DeviceItem>,
    isConnecting: Boolean,
    isPairing: Boolean,
    onDisassociate: (PreConnectionViewModel.DeviceItem) -> Unit,
    onAllowConnection: (PreConnectionViewModel.DeviceItem, Boolean) -> Unit,
    onAddWatch: () -> Unit,
    bannerSlot: @Composable () -> Unit = {},
) {
    val isBusy = isConnecting || isPairing

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding(),
        ) {
            ScreenTitle(
                text = stringResource(id = R.string.app_name),
                subtitle = when {
                    isPairing -> stringResource(R.string.pairing_watch_status)
                    isConnecting -> stringResource(R.string.connecting_watch_status)
                    pairedDevices.isEmpty() -> stringResource(R.string.ready_to_pair_watch)
                    else -> watchName
                },
                trailing = {
                    InfoButton(
                        infoText = stringResource(R.string.connection_screen_info) +
                            "<p>" + org.avmedia.gshockapi.io.TideStations.ATTRIBUTION + "</p>" +
                            "<p>v" + BuildConfig.VERSION_NAME + "</p>"
                    )
                },
            )
            SyncProgressBar(visible = isBusy)

            bannerSlot()

            WatchShowcase(
                imageResId = watchImageResId(watchName),
                isAlwaysConnected = org.avmedia.gshockapi.WatchInfo.isAlwaysConnected(watchName),
                instructionResId = connectInstructionResId(watchName),
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 16.dp),
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (pairedDevices.isNotEmpty()) {
                    BusyLockContainer(locked = isBusy) {
                        PairedDeviceList(
                            devices = pairedDevices,
                            onDisassociate = onDisassociate,
                            onAllowConnection = onAllowConnection,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 220.dp),
                        )
                    }
                }

                AddWatchButton(
                    shouldPulse = pairedDevices.isEmpty(),
                    enabled = !isConnecting,
                    isLoading = isPairing,
                    onClick = onAddWatch,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun AddWatchButton(
    shouldPulse: Boolean,
    enabled: Boolean,
    isLoading: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val pulseModifier = if (shouldPulse) {
        val transition = rememberInfiniteTransition("pair_pulse")
        val pulseAlphaState = transition.animateFloat(
            initialValue = 1f,
            targetValue = 0.72f,
            animationSpec = infiniteRepeatable(
                tween(1100, easing = LinearEasing),
                RepeatMode.Reverse,
            ),
            label = "pulseAlpha",
        )
        Modifier.graphicsLayer { alpha = pulseAlphaState.value }
    } else {
        Modifier
    }

    AppButton(
        text = stringResource(R.string.add_watch),
        onClick = onClick,
        enabled = enabled,
        isLoading = isLoading,
        style = AppButtonStyle.Primary,
        icon = Icons.Rounded.Add,
        modifier = modifier.then(pulseModifier),
    )
}

@ThemePreviews
@Composable
private fun PreConnectionScreenPreview() {
    PreviewContainer {
        PreConnectionContent(
            watchName = "CASIO GA-B2100",
            pairedDevices = listOf(
                PreConnectionViewModel.DeviceItem(
                    name = "GA-B2100",
                    address = "AA:BB:CC:DD:EE:01",
                    isLastUsed = true,
                ),
            ),
            isConnecting = false,
            isPairing = false,
            onDisassociate = {},
            onAllowConnection = { _, _ -> },
            onAddWatch = {},
        )
    }
}

/** The connection instruction shown under the watch picture, for watches that need their own. */
fun connectInstructionResId(watchName: String): Int? = when {
    "OCW-S400" in watchName -> R.string.ocw_s400_connect_instruction
    "OCW-S7000" in watchName -> R.string.ocw_s7000_connect_instruction
    else -> null
}

@Composable
fun PreparingPairingDialog(visible: Boolean, ptrConnectionViewModel: PreConnectionViewModel) {
    if (!visible) return
    AlertDialog(
        onDismissRequest = { ptrConnectionViewModel.hidePreparing() },
        shape = MaterialTheme.shapes.large,
        title = {
            Text(
                text = stringResource(R.string.looking_for_a_device),
                style = MaterialTheme.typography.headlineSmall,
            )
        },
        text = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                Spacer(modifier = Modifier.width(16.dp))
                Text(
                    text = stringResource(R.string.press_and_hold_connection_button_to_continue),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = { ptrConnectionViewModel.hidePreparing() }) {
                Text(text = stringResource(android.R.string.cancel))
            }
        }
    )
}
