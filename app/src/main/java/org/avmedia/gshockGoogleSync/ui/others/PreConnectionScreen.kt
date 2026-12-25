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
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Watch
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.avmedia.gshockGoogleSync.BuildConfig
import org.avmedia.gshockGoogleSync.R
import org.avmedia.gshockGoogleSync.theme.GShockSmartSyncTheme
import org.avmedia.gshockGoogleSync.ui.common.AppButton
import org.avmedia.gshockGoogleSync.ui.common.AppButtonStyle
import org.avmedia.gshockGoogleSync.ui.common.AppCard
import org.avmedia.gshockGoogleSync.ui.common.AppSnackbar
import org.avmedia.gshockGoogleSync.ui.common.BusyLockContainer
import org.avmedia.gshockGoogleSync.ui.common.InfoButton
import org.avmedia.gshockGoogleSync.ui.common.ScreenTitle
import org.avmedia.gshockGoogleSync.ui.common.SyncProgressBar
import org.avmedia.gshockGoogleSync.ui.common.isAlwaysConnectedWatch
import org.avmedia.gshockGoogleSync.ui.common.resolveWatchDrawable
import org.avmedia.gshockGoogleSync.utils.LocalDataStorage
import org.avmedia.gshockGoogleSync.utils.Utils
import org.avmedia.gshockapi.ICDPDelegate
import timber.log.Timber

private const val BOND_STATE_NONE = BluetoothDevice.BOND_NONE
private const val BOND_STATE_BONDING = BluetoothDevice.BOND_BONDING
private const val BOND_STATE_BONDED = BluetoothDevice.BOND_BONDED
private const val PAIRING_TIMEOUT_MS = 60000L

@Composable
fun PreConnectionRoute(
    viewModel: PreConnectionViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    PreConnectionScreen(
        state = uiState,
        onIntent = viewModel::onIntent,
        onAssociateWithUi = viewModel::associateWithUi,
        onAssociate = viewModel::associate,
    )
}

@SuppressLint("MissingPermission")
@Composable
fun PreConnectionScreen(
    state: PreConnectionUiState,
    onIntent: (PreConnectionIntent) -> Unit,
    onAssociateWithUi: (Context, ICDPDelegate) -> Unit,
    onAssociate: (Context, ICDPDelegate) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val timeoutJob = remember { mutableStateOf<Job?>(null) }

    val handleSuccessfulPairing = { device: BluetoothDevice ->
        timeoutJob.value?.cancel()
        val deviceLog: Map<String, String> = CompanionDeviceHelper.createDeviceLog(device)
        Timber.i("Pairing success detected: $deviceLog")

        val name = device.name ?: ""
        scope.launch(Dispatchers.IO) {
            LocalDataStorage.setDeviceName(context, device.address, name)
        }
        onIntent(PreConnectionIntent.SelectDevice(device.address, name))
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

                    if (device != null) {
                        when (bondState) {
                            BOND_STATE_BONDING -> onIntent(PreConnectionIntent.SetPairing(true))
                            BOND_STATE_BONDED -> {
                                onIntent(PreConnectionIntent.SetPairing(false))
                                handleSuccessfulPairing(device)
                            }
                            BOND_STATE_NONE ->
                                if (prevBondState == BOND_STATE_BONDING) {
                                    onIntent(PreConnectionIntent.SetPairing(false))
                                    timeoutJob.value?.cancel()
                                }
                        }
                    }
                }
            }
        }

        val filter = IntentFilter(BluetoothDevice.ACTION_BOND_STATE_CHANGED)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.registerReceiver(receiver, filter, Context.RECEIVER_EXPORTED)
        } else {
            context.registerReceiver(receiver, filter)
        }

        onDispose {
            context.unregisterReceiver(receiver)
            timeoutJob.value?.cancel()
        }
    }

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val device = CompanionDeviceHelper.extractDevice(result.data)
            if (device != null) {
                if (device.bondState != BluetoothDevice.BOND_BONDED) {
                    Timber.i("Starting OS pairing (createBond) for ${device.address}")
                    onIntent(PreConnectionIntent.SetPairing(true))
                    device.createBond()
                    timeoutJob.value?.cancel()
                    timeoutJob.value = scope.launch {
                        delay(PAIRING_TIMEOUT_MS)
                        onIntent(PreConnectionIntent.SetPairing(false))
                        Timber.w("Pairing timed out")
                    }
                } else {
                    handleSuccessfulPairing(device)
                }
            }
        } else {
            Timber.i("CDM Association cancelled by user")
        }
    }

    PreparingPairingDialog(
        visible = state.showPreparing,
        onDismiss = { onIntent(PreConnectionIntent.HidePreparing) },
    )

    LaunchedEffect(state.triggerPairing) {
        if (state.triggerPairing) {
            onAssociate(
                context,
                object : ICDPDelegate {
                    override fun onChooserReady(chooserLauncher: IntentSender) {
                        launcher.launch(IntentSenderRequest.Builder(chooserLauncher).build())
                        onIntent(PreConnectionIntent.PairingTriggered)
                    }

                    override fun onError(error: String) {
                        AppSnackbar("Auto-pairing error: $error")
                        onIntent(PreConnectionIntent.PairingTriggered)
                    }
                }
            )
        }
    }

    val transition = rememberInfiniteTransition("pair_pulse")
    val pulseAlpha by transition.animateFloat(
        initialValue = 1f,
        targetValue = 0.72f,
        animationSpec = infiniteRepeatable(
            tween(1100, easing = LinearEasing),
            RepeatMode.Reverse
        ),
        label = "pulseAlpha",
    )

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding(),
        ) {
            ScreenTitle(
                text = "G-Shock Smart Sync",
                subtitle = when {
                    state.isPairing -> "Pairing watch…"
                    state.isConnecting -> "Connecting to watch…"
                    state.pairedDevices.isEmpty() -> "Ready to pair a watch"
                    else -> state.watchName
                },
                trailing = {
                    InfoButton(
                        infoText = stringResource(R.string.connection_screen_info) +
                            " v" + BuildConfig.VERSION_NAME
                    )
                },
            )
            SyncProgressBar(visible = state.isConnecting || state.isPairing)

            WatchShowcase(
                imageResId = resolveWatchDrawable(state.watchName),
                isAlwaysConnected = isAlwaysConnectedWatch(state.watchName),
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
                if (state.pairedDevices.isNotEmpty()) {
                    BusyLockContainer(locked = state.isConnecting || state.isPairing) {
                        PairedWatchesCard(
                            devices = state.pairedDevices,
                            onSelect = { device ->
                                onIntent(
                                    PreConnectionIntent.SelectDevice(
                                        Utils.sanitizeMacAddress(device.address),
                                        device.name
                                    )
                                )
                            },
                            onDisassociate = { device ->
                                onIntent(
                                    PreConnectionIntent.DisassociateDevice(
                                        context,
                                        Utils.sanitizeMacAddress(device.address)
                                    )
                                )
                                scope.launch(Dispatchers.IO) {
                                    LocalDataStorage.removeDeviceAddress(context, device.address)
                                }
                            },
                        )
                    }
                }

                AppButton(
                    text = stringResource(R.string.add_watch),
                    onClick = {
                        onAssociateWithUi(
                            context,
                            object : ICDPDelegate {
                                override fun onChooserReady(chooserLauncher: IntentSender) {
                                    launcher.launch(
                                        IntentSenderRequest.Builder(chooserLauncher).build()
                                    )
                                }

                                override fun onError(error: String) {
                                    Timber.i(error)
                                }
                            }
                        )
                    },
                    enabled = !state.isConnecting,
                    style = AppButtonStyle.Primary,
                    icon = Icons.Rounded.Add,
                    isLoading = state.isPairing,
                    modifier = Modifier
                        .fillMaxWidth()
                        .alpha(if (state.pairedDevices.isEmpty()) pulseAlpha else 1f),
                )
            }
        }
    }
}

@Composable
private fun PairedWatchesCard(
    devices: List<PreConnectionViewModel.DeviceItem>,
    onSelect: (PreConnectionViewModel.DeviceItem) -> Unit,
    onDisassociate: (PreConnectionViewModel.DeviceItem) -> Unit,
) {
    AppCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "PAIRED WATCHES",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 6.dp),
            )
            devices.forEachIndexed { index, device ->
                if (index > 0) {
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelect(device) }
                        .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(
                                if (device.isLastUsed) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceContainerHighest
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Watch,
                            contentDescription = null,
                            tint = if (device.isLastUsed) MaterialTheme.colorScheme.onPrimaryContainer
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = device.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (device.isLastUsed) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier.padding(end = 4.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = "Selected",
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.size(13.dp),
                                )
                                Text(
                                    text = "Active",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                )
                            }
                        }
                    }
                    IconButton(
                        onClick = { onDisassociate(device) },
                        modifier = Modifier.size(36.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Remove watch",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
        }
    }
}

@Composable
fun PreparingPairingDialog(visible: Boolean, onDismiss: () -> Unit) {
    if (!visible) return
    AlertDialog(
        onDismissRequest = onDismiss,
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
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(android.R.string.cancel))
            }
        }
    )
}

@Preview(showBackground = true)
@Composable
private fun PreConnectionPreview() {
    GShockSmartSyncTheme(darkTheme = true, dynamicColor = false) {
        PreConnectionScreen(
            state = PreConnectionUiState(
                watchName = "CASIO GA-B2100",
                pairedDevices = listOf(
                    PreConnectionViewModel.DeviceItem("GA-B2100", "AA:BB:CC:DD:EE:01", true)
                ),
            ),
            onIntent = {},
            onAssociateWithUi = { _, _ -> },
            onAssociate = { _, _ -> },
        )
    }
}
