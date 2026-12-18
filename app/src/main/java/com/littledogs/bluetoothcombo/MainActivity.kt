package com.littledogs.bluetoothcombo

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothA2dp
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.littledogs.bluetoothcombo.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {
    private lateinit var binding: ActivityMainBinding
    private lateinit var bluetoothAdapter: BluetoothAdapter
    private var a2dpProfile: BluetoothA2dp? = null
    private var pairedDevices = listOf<BluetoothDevice>()

    private val permissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
            if (result.values.all { it }) {
                refreshDevices()
            } else {
                binding.statusText.text = getString(R.string.status_permission)
            }
        }

    private val bluetoothStateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            refreshDevices()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val manager = getSystemService(BluetoothManager::class.java)
        bluetoothAdapter = manager.adapter

        binding.connectButton.setOnClickListener { connectSelectedDevices() }

        val permissions = mutableListOf(Manifest.permission.ACCESS_FINE_LOCATION)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            permissions += listOf(
                Manifest.permission.BLUETOOTH_CONNECT,
                Manifest.permission.BLUETOOTH_SCAN,
            )
        }
        requestPermissionsIfNeeded(permissions)
    }

    override fun onStart() {
        super.onStart()
        registerReceiver(
            bluetoothStateReceiver,
            IntentFilter(BluetoothAdapter.ACTION_STATE_CHANGED),
        )
    }

    override fun onStop() {
        super.onStop()
        unregisterReceiver(bluetoothStateReceiver)
    }

    override fun onDestroy() {
        bluetoothAdapter.closeProfileProxy(BluetoothProfile.A2DP, a2dpProfile)
        super.onDestroy()
    }

    private fun requestPermissionsIfNeeded(permissions: List<String>) {
        val missing = permissions.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }
        if (missing.isEmpty()) {
            refreshDevices()
        } else {
            permissionLauncher.launch(missing.toTypedArray())
        }
    }

    private fun refreshDevices() {
        if (!bluetoothAdapter.isEnabled) {
            binding.statusText.text = getString(R.string.status_bluetooth_off)
            setDeviceSpinners(emptyList())
            return
        }

        if (!hasBluetoothConnectPermission()) {
            binding.statusText.text = getString(R.string.status_permission)
            return
        }

        pairedDevices = bluetoothAdapter.bondedDevices
            .filter { !it.name.isNullOrBlank() }
            .sortedBy { it.name }

        setDeviceSpinners(pairedDevices)
        binding.statusText.text = if (pairedDevices.isEmpty()) {
            getString(R.string.no_paired_devices)
        } else {
            "${pairedDevices.size} paired devices"
        }

        bluetoothAdapter.getProfileProxy(this, object : BluetoothProfile.ServiceListener {
            override fun onServiceConnected(profile: Int, proxy: BluetoothProfile) {
                if (profile == BluetoothProfile.A2DP) {
                    a2dpProfile = proxy as BluetoothA2dp
                }
            }

            override fun onServiceDisconnected(profile: Int) {
                if (profile == BluetoothProfile.A2DP) {
                    a2dpProfile = null
                }
            }
        }, BluetoothProfile.A2DP)
    }

    private fun setDeviceSpinners(devices: List<BluetoothDevice>) {
        val names = if (devices.isEmpty()) {
            listOf(getString(R.string.no_paired_devices))
        } else {
            devices.map { device -> "${device.name} (${device.address})" }
        }
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, names)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        binding.deviceOne.adapter = adapter
        binding.deviceTwo.adapter = adapter
        binding.connectButton.isEnabled = devices.size >= 2
    }

    private fun connectSelectedDevices() {
        val firstIndex = binding.deviceOne.selectedItemPosition
        val secondIndex = binding.deviceTwo.selectedItemPosition
        if (pairedDevices.size < 2 ||
            firstIndex == secondIndex ||
            firstIndex !in pairedDevices.indices ||
            secondIndex !in pairedDevices.indices
        ) {
            binding.statusText.text = getString(R.string.select_two_devices)
            return
        }

        binding.statusText.text = getString(R.string.connecting)
        val first = pairedDevices[firstIndex]
        val second = pairedDevices[secondIndex]

        val firstConnected = tryConnectA2dp(first)
        val secondConnected = tryConnectA2dp(second)
        val success = firstConnected && secondConnected
        binding.statusText.text = if (success) {
            getString(R.string.connected)
        } else {
            "Android refused one or both profile connections. " +
                "Use your phone's Bluetooth/Dual Audio settings."
        }
    }

    private fun tryConnectA2dp(device: BluetoothDevice): Boolean {
        val profile = a2dpProfile ?: return false
        return try {
            val connect = BluetoothA2dp::class.java.getMethod(
                "connect",
                BluetoothDevice::class.java,
            )
            connect.invoke(profile, device) as? Boolean ?: false
        } catch (exception: ReflectiveOperationException) {
            false
        } catch (exception: SecurityException) {
            false
        }
    }

    private fun hasBluetoothConnectPermission(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.BLUETOOTH_CONNECT,
            ) == PackageManager.PERMISSION_GRANTED
}
