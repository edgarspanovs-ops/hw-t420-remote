package com.t420remote.app.controller

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothA2dp
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import android.provider.Settings
import androidx.core.content.ContextCompat
import com.t420remote.app.model.ConnectionStatus
import com.t420remote.app.model.PairedSoundbar
import com.t420remote.app.model.SoundbarMath

data class BluetoothSnapshot(
    val status: ConnectionStatus,
    val selectedDeviceName: String,
    val selectedDeviceAddress: String?,
    val activeAudioRouteName: String?,
    val isAudioRoutedToBluetooth: Boolean,
    val pairedDevices: List<PairedSoundbar>
)

class BluetoothController(
    private val context: Context,
    private val onSnapshotChanged: (BluetoothSnapshot) -> Unit
) {
    private val prefs = context.getSharedPreferences("t420_remote_prefs", Context.MODE_PRIVATE)
    private val bluetoothManager = context.getSystemService(BluetoothManager::class.java)
    private val bluetoothAdapter: BluetoothAdapter? = bluetoothManager?.adapter
    private val audioManager = context.getSystemService(AudioManager::class.java)

    private var a2dpProxy: BluetoothA2dp? = null
    private var receiverRegistered = false

    private val profileListener = object : BluetoothProfile.ServiceListener {
        override fun onServiceConnected(profile: Int, proxy: BluetoothProfile) {
            if (profile == BluetoothProfile.A2DP) {
                a2dpProxy = proxy as? BluetoothA2dp
                refresh()
            }
        }

        override fun onServiceDisconnected(profile: Int) {
            if (profile == BluetoothProfile.A2DP) {
                a2dpProxy = null
                refresh()
            }
        }
    }

    private val bluetoothReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            refresh()
        }
    }

    fun hasConnectPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.BLUETOOTH_CONNECT
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun start() {
        if (!receiverRegistered) {
            val filter = IntentFilter().apply {
                addAction(BluetoothAdapter.ACTION_STATE_CHANGED)
                addAction(BluetoothA2dp.ACTION_CONNECTION_STATE_CHANGED)
                addAction(BluetoothDevice.ACTION_ACL_CONNECTED)
                addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED)
                addAction(AudioManager.ACTION_AUDIO_BECOMING_NOISY)
            }
            ContextCompat.registerReceiver(
                context,
                bluetoothReceiver,
                filter,
                ContextCompat.RECEIVER_EXPORTED
            )
            receiverRegistered = true
        }
        bindA2dpProxyIfPermitted()
        refresh()
    }

    fun stop() {
        if (receiverRegistered) {
            runCatching { context.unregisterReceiver(bluetoothReceiver) }
            receiverRegistered = false
        }
        a2dpProxy?.let { proxy ->
            runCatching {
                bluetoothAdapter?.closeProfileProxy(BluetoothProfile.A2DP, proxy)
            }
        }
        a2dpProxy = null
    }

    fun bindA2dpProxyIfPermitted() {
        val adapter = bluetoothAdapter ?: return
        if (a2dpProxy == null && hasConnectPermission()) {
            runCatching {
                adapter.getProfileProxy(context, profileListener, BluetoothProfile.A2DP)
            }
        }
    }

    fun selectDevice(address: String, name: String) {
        prefs.edit()
            .putString(KEY_SAVED_ADDRESS, address)
            .putString(KEY_SAVED_NAME, name)
            .apply()
        refresh()
    }

    /**
     * Attempts to wake/connect the saved HW-T420 over A2DP. On modern Android versions where
     * direct reflection onto BluetoothA2dp.connect() is restricted for non-system apps, this
     * gracefully opens the system Bluetooth settings panel so the user can tap the soundbar.
     */
    @SuppressLint("MissingPermission")
    fun attemptReconnectOrOpenSettings(): String {
        val adapter = bluetoothAdapter ?: return "Bluetooth is not supported on this device."
        if (!hasConnectPermission()) {
            return "Grant Bluetooth permission first to check or connect your soundbar."
        }
        if (!adapter.isEnabled) {
            openBluetoothSettings()
            return "Turn on Bluetooth, then tap your Samsung Soundbar."
        }

        val savedAddress = prefs.getString(KEY_SAVED_ADDRESS, null)
        val bonded = runCatching { adapter.bondedDevices.orEmpty() }.getOrDefault(emptySet())
        val target = bonded.firstOrNull { it.address == savedAddress }
            ?: bonded.firstOrNull { SoundbarMath.isLikelySamsungSoundbar(safeDeviceName(it)) }

        if (target != null && a2dpProxy != null) {
            val invoked = runCatching {
                val method = BluetoothA2dp::class.java.getMethod(
                    "connect",
                    BluetoothDevice::class.java
                )
                method.invoke(a2dpProxy, target) as? Boolean ?: false
            }.getOrDefault(false)

            if (invoked) {
                refresh()
                return "Connecting to ${safeDeviceName(target)}…"
            }
        }

        openBluetoothSettings()
        return if (target != null) {
            "Tap '${safeDeviceName(target)}' in Bluetooth settings to wake & connect."
        } else {
            "Pair '[AV] Samsung Soundbar T4-Series' (PIN 0000 if asked)."
        }
    }

    fun openBluetoothSettings() {
        val intent = Intent(Settings.ACTION_BLUETOOTH_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    @SuppressLint("MissingPermission")
    fun refresh() {
        val adapter = bluetoothAdapter
        val savedAddress = prefs.getString(KEY_SAVED_ADDRESS, null)
        val savedName = prefs.getString(KEY_SAVED_NAME, DEFAULT_SOUNDBAR_NAME)
            ?: DEFAULT_SOUNDBAR_NAME

        val activeBtOutput = findActiveBluetoothOutputDevice()
        val isRoutedToBt = activeBtOutput != null
        val activeRouteName = activeBtOutput?.productName?.toString()?.takeIf { it.isNotBlank() }

        if (adapter == null) {
            onSnapshotChanged(
                BluetoothSnapshot(
                    status = ConnectionStatus.UNSUPPORTED,
                    selectedDeviceName = savedName,
                    selectedDeviceAddress = savedAddress,
                    activeAudioRouteName = activeRouteName,
                    isAudioRoutedToBluetooth = isRoutedToBt,
                    pairedDevices = emptyList()
                )
            )
            return
        }

        if (!hasConnectPermission()) {
            onSnapshotChanged(
                BluetoothSnapshot(
                    status = ConnectionStatus.PERMISSION_REQUIRED,
                    selectedDeviceName = activeRouteName ?: savedName,
                    selectedDeviceAddress = savedAddress,
                    activeAudioRouteName = activeRouteName,
                    isAudioRoutedToBluetooth = isRoutedToBt,
                    pairedDevices = emptyList()
                )
            )
            return
        }

        bindA2dpProxyIfPermitted()

        if (!adapter.isEnabled) {
            onSnapshotChanged(
                BluetoothSnapshot(
                    status = ConnectionStatus.BLUETOOTH_OFF,
                    selectedDeviceName = savedName,
                    selectedDeviceAddress = savedAddress,
                    activeAudioRouteName = null,
                    isAudioRoutedToBluetooth = false,
                    pairedDevices = emptyList()
                )
            )
            return
        }

        val bonded = runCatching { adapter.bondedDevices.orEmpty() }.getOrDefault(emptySet())
        val connectedA2dpAddresses = runCatching {
            a2dpProxy?.connectedDevices?.map { it.address }?.toSet().orEmpty()
        }.getOrDefault(emptySet())

        val pairedList = bonded.map { device ->
            val name = safeDeviceName(device)
            PairedSoundbar(
                name = name,
                address = device.address,
                isSamsungSoundbar = SoundbarMath.isLikelySamsungSoundbar(name),
                isConnected = connectedA2dpAddresses.contains(device.address) ||
                    (isRoutedToBt && activeRouteName != null &&
                        activeRouteName.equals(name, ignoreCase = true))
            )
        }.sortedWith(
            compareByDescending<PairedSoundbar> { it.isConnected }
                .thenByDescending { it.isSamsungSoundbar }
                .thenBy { it.name.lowercase() }
        )

        val selectedDevice = pairedList.firstOrNull { it.address == savedAddress }
            ?: pairedList.firstOrNull { it.isSamsungSoundbar && it.isConnected }
            ?: pairedList.firstOrNull { it.isSamsungSoundbar }
            ?: pairedList.firstOrNull { it.isConnected }

        val selectedAddr = selectedDevice?.address ?: savedAddress
        val selectedDisplayName = selectedDevice?.name ?: activeRouteName ?: savedName

        val connectionStatus = when {
            selectedDevice?.isConnected == true -> ConnectionStatus.CONNECTED
            isRoutedToBt -> ConnectionStatus.CONNECTED
            else -> {
                val rawDevice = bonded.firstOrNull { it.address == selectedAddr }
                val profileState = if (rawDevice != null && a2dpProxy != null) {
                    runCatching { a2dpProxy?.getConnectionState(rawDevice) }.getOrNull()
                } else {
                    null
                }
                when (profileState) {
                    BluetoothProfile.STATE_CONNECTED -> ConnectionStatus.CONNECTED
                    BluetoothProfile.STATE_CONNECTING -> ConnectionStatus.CONNECTING
                    else -> ConnectionStatus.DISCONNECTED
                }
            }
        }

        onSnapshotChanged(
            BluetoothSnapshot(
                status = connectionStatus,
                selectedDeviceName = selectedDisplayName,
                selectedDeviceAddress = selectedAddr,
                activeAudioRouteName = activeRouteName,
                isAudioRoutedToBluetooth = isRoutedToBt,
                pairedDevices = pairedList
            )
        )
    }

    private fun findActiveBluetoothOutputDevice(): AudioDeviceInfo? {
        val outputs = audioManager?.getDevices(AudioManager.GET_DEVICES_OUTPUTS) ?: return null
        return outputs.firstOrNull {
            it.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                    it.type == AudioDeviceInfo.TYPE_BLE_HEADSET)
        }
    }

    @SuppressLint("MissingPermission")
    private fun safeDeviceName(device: BluetoothDevice): String {
        return runCatching { device.name }.getOrNull()?.takeIf { it.isNotBlank() }
            ?: device.address
    }

    companion object {
        private const val KEY_SAVED_ADDRESS = "saved_bt_address"
        private const val KEY_SAVED_NAME = "saved_bt_name"
        const val DEFAULT_SOUNDBAR_NAME = "[AV] Samsung Soundbar T4-Series"
    }
}
