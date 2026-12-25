package org.avmedia.gshockGoogleSync.ui.others

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.content.Context
import android.content.IntentSender
import android.os.Build
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.avmedia.gshockGoogleSync.R
import org.avmedia.gshockGoogleSync.core.events.WatchEventBus
import org.avmedia.gshockGoogleSync.data.repository.GShockRepository
import org.avmedia.gshockGoogleSync.pairing.DeviceAssociationManager
import org.avmedia.gshockGoogleSync.utils.CrashReportHelper
import org.avmedia.gshockGoogleSync.utils.LocalDataStorage
import org.avmedia.gshockapi.ICDPDelegate
import timber.log.Timber
import javax.inject.Inject

@Immutable
data class PreConnectionUiState(
    val watchName: String = "",
    val triggerPairing: Boolean = false,
    val pairedDevices: List<PreConnectionViewModel.DeviceItem> = emptyList(),
    val showPreparing: Boolean = false,
    val isConnecting: Boolean = false,
    val isPairing: Boolean = false,
)

sealed interface PreConnectionIntent {
    data class SelectDevice(val address: String, val name: String) : PreConnectionIntent
    data class DisassociateDevice(val context: Context, val address: String) : PreConnectionIntent
    data object HidePreparing : PreConnectionIntent
    data object PairingTriggered : PreConnectionIntent
    data class SetPairing(val isPairing: Boolean) : PreConnectionIntent
    data object RefreshPairedDevices : PreConnectionIntent
}

@HiltViewModel
class PreConnectionViewModel @Inject constructor(
    private val api: GShockRepository,
    private val deviceAssociationManager: DeviceAssociationManager,
    private val watchEventBus: WatchEventBus,
    @param:ApplicationContext private val appContext: Context,
) : ViewModel() {

    companion object {
        private const val KEY_LAST_DEVICE_NAME = "LastDeviceName"
        private const val KEY_LAST_DEVICE_ADDRESS = "LastDeviceAddress"
        private const val EVENT_DEVICE_NAME = "DeviceName"
        private const val EVENT_DEVICE_ADDRESS = "DeviceAddress"
        private const val EVENT_NO_PAIRED = "NoPairedDevices"
        private const val PREFIX_CASIO = "CASIO"

        internal fun formatDeviceNames(items: List<DeviceItem>): List<DeviceItem> {
            val nameCount = mutableMapOf<String, Int>()
            items.forEach { item ->
                val baseName = item.name.removePrefix(PREFIX_CASIO).trim()
                nameCount[baseName] = nameCount.getOrDefault(baseName, 0) + 1
            }

            val currentCount = mutableMapOf<String, Int>()
            return items.map { item ->
                val baseName = item.name.removePrefix(PREFIX_CASIO).trim()
                val total = nameCount[baseName] ?: 1
                val formattedName = if (total > 1) {
                    val index = currentCount.getOrDefault(baseName, 0) + 1
                    currentCount[baseName] = index
                    "$baseName-$index"
                } else {
                    baseName
                }
                item.copy(name = formattedName)
            }
        }
    }

    @Immutable
    data class DeviceItem(val name: String, val address: String, val isLastUsed: Boolean)

    private val noWatchString = appContext.getString(R.string.no_watch)

    private val _uiState = MutableStateFlow(PreConnectionUiState(watchName = noWatchString))
    val uiState: StateFlow<PreConnectionUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val savedName = LocalDataStorage.get(appContext, KEY_LAST_DEVICE_NAME, noWatchString)
                ?: noWatchString
            _uiState.update { it.copy(watchName = savedName) }
            loadPairedDevices()
        }
        observeEvents()
    }

    fun onIntent(intent: PreConnectionIntent) {
        when (intent) {
            is PreConnectionIntent.SelectDevice -> setDevice(intent.address, intent.name)
            is PreConnectionIntent.DisassociateDevice -> disassociate(intent.context, intent.address)
            PreConnectionIntent.HidePreparing -> _uiState.update { it.copy(showPreparing = false, isPairing = false) }
            PreConnectionIntent.PairingTriggered -> _uiState.update { it.copy(triggerPairing = false) }
            is PreConnectionIntent.SetPairing -> _uiState.update { it.copy(isPairing = intent.isPairing) }
            PreConnectionIntent.RefreshPairedDevices -> loadPairedDevices()
        }
    }

    private fun observeEvents() {
        watchEventBus.observe(
            EVENT_DEVICE_NAME,
            EVENT_DEVICE_ADDRESS,
            EVENT_NO_PAIRED,
            "ConnectionStarted",
            "WatchInitializationCompleted",
            "ConnectionFailed",
            "Disconnect",
            "ApiError",
        )
            .onEach { event ->
                when (event.name) {
                    EVENT_DEVICE_NAME -> {
                        val deviceName = (event.payload as? String)
                            ?.takeIf { it.isNotBlank() } ?: noWatchString
                        _uiState.update { it.copy(watchName = deviceName) }
                    }

                    EVENT_DEVICE_ADDRESS -> {
                        val address = event.payload as? String
                        if (!address.isNullOrBlank()) {
                            LocalDataStorage.put(appContext, KEY_LAST_DEVICE_ADDRESS, address)
                            loadPairedDevices()
                        }
                    }

                    "ConnectionStarted" -> _uiState.update { it.copy(isConnecting = true) }

                    "WatchInitializationCompleted",
                    "ConnectionFailed",
                    "Disconnect",
                    "ApiError" -> _uiState.update { it.copy(isConnecting = false) }

                    EVENT_NO_PAIRED -> {
                        // Handle no devices if necessary
                    }
                }
            }
            .launchIn(viewModelScope)
    }

    fun associateWithUi(context: Context, delegate: ICDPDelegate) {
        try {
            if (context is android.app.Activity && context.isFinishing) {
                delegate.onError(appContext.getString(R.string.pairing_activity_finishing))
                return
            }

            _uiState.update { it.copy(isPairing = true) }
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                _uiState.update { it.copy(showPreparing = true) }
            }

            associate(context, object : ICDPDelegate {
                override fun onChooserReady(chooserLauncher: IntentSender) {
                    _uiState.update { it.copy(showPreparing = false, isPairing = false) }
                    delegate.onChooserReady(chooserLauncher)
                }

                override fun onError(error: String) {
                    _uiState.update { it.copy(showPreparing = false, isPairing = false) }
                    delegate.onError(error)
                }
            })
        } catch (e: Exception) {
            _uiState.update { it.copy(showPreparing = false, isPairing = false) }
            delegate.onError(
                appContext.getString(R.string.pairing_failed_generic, e.message ?: "Unknown error")
            )
        }
    }

    fun associate(context: Context, delegate: ICDPDelegate) {
        api.associate(context, delegate)
    }

    private fun loadPairedDevices() {
        val associations = api.getAssociationsWithNames(appContext)
        val lastAddress = LocalDataStorage.get(appContext, KEY_LAST_DEVICE_ADDRESS, "")
        val lastDeviceName = LocalDataStorage.get(appContext, KEY_LAST_DEVICE_NAME, noWatchString)
            ?.takeIf { it.isNotBlank() && it != noWatchString }

        val items = associations
            .distinctBy { it.address.lowercase() }
            .map { association ->
                val isLastUsed = association.address.equals(lastAddress, ignoreCase = true)
                val name = association.name

                val resolvedName = when {
                    !name.isNullOrBlank() -> name
                    else -> LocalDataStorage.getDeviceName(appContext, association.address)
                        ?.takeIf { it.isNotBlank() }
                        ?: if (isLastUsed && lastDeviceName != null) lastDeviceName else noWatchString
                }
                DeviceItem(resolvedName, association.address, isLastUsed)
            }

        _uiState.update { it.copy(pairedDevices = formatDeviceNames(items)) }
    }

    private fun setDevice(address: String, name: String) {
        viewModelScope.launch {
            try {
                Timber.i(
                    "Updating local storage: %s",
                    mapOf("address" to address, "name" to name, "action" to "setting_device")
                )

                LocalDataStorage.put(appContext, KEY_LAST_DEVICE_ADDRESS, address)
                LocalDataStorage.addDeviceAddress(appContext, address)
                LocalDataStorage.put(appContext, KEY_LAST_DEVICE_NAME, name)
                LocalDataStorage.setDeviceName(appContext, address, name)

                _uiState.update { it.copy(watchName = name) }

                deviceAssociationManager.syncAssociations()
                loadPairedDevices()
                CrashReportHelper.clearPairingCrashFlag(appContext)
            } catch (e: Exception) {
                Timber.e(e, "Failed to set device")
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun disassociate(context: Context, address: String) {
        viewModelScope.launch {
            try {
                api.disassociate(context, address)
                LocalDataStorage.removeDeviceAddress(context, address)

                @Suppress("DEPRECATION")
                val adapter = BluetoothAdapter.getDefaultAdapter()
                val device: BluetoothDevice? = adapter?.getRemoteDevice(address)
                device?.let { btDevice ->
                    if (btDevice.bondState != BluetoothDevice.BOND_NONE) {
                        Timber.i(
                            "Device $address bonded (state: ${btDevice.bondState}). CDM disassociate initiated unbond process."
                        )
                    }
                }

                val lastAddress = LocalDataStorage.get(context, KEY_LAST_DEVICE_ADDRESS, "")
                if (address.equals(lastAddress, ignoreCase = true)) {
                    LocalDataStorage.put(context, KEY_LAST_DEVICE_ADDRESS, "")
                    LocalDataStorage.put(context, KEY_LAST_DEVICE_NAME, noWatchString)
                    _uiState.update { it.copy(watchName = noWatchString) }
                }

                deviceAssociationManager.syncAssociations()
                loadPairedDevices()
                Timber.i(
                    "Device $address removed from app. Bond cleanup via CDM (user may need to forget in Settings if persists)."
                )
            } catch (e: Exception) {
                Timber.e(e, "Failed to disassociate device: $address")
            }
        }
    }
}
