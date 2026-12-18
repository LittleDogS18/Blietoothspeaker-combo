package com.littledogs.bluetoothcombo.bluetooth

import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.Intent
import android.provider.Settings

data class PairedBluetoothDevice(
    val name: String,
    val address: String,
) {
    val displayName: String
        get() = "$name ($address)"
}

class BluetoothDeviceRepository(context: Context) {
    private val adapter = context
        .getSystemService(BluetoothManager::class.java)
        ?.adapter

    val isBluetoothSupported: Boolean
        get() = adapter != null

    val isBluetoothEnabled: Boolean
        get() = adapter?.isEnabled == true

    fun getPairedDevices(): List<PairedBluetoothDevice> =
        adapter?.bondedDevices
            .orEmpty()
            .map { device ->
                PairedBluetoothDevice(
                    name = device.name?.takeIf(String::isNotBlank) ?: device.address,
                    address = device.address,
                )
            }
            .sortedBy(PairedBluetoothDevice::name)

    fun bluetoothSettingsIntent() = Intent(Settings.ACTION_BLUETOOTH_SETTINGS)
}
