package com.littledogs.bluetoothcombo.ui

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.ArrayAdapter
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.google.android.material.snackbar.Snackbar
import com.littledogs.bluetoothcombo.R
import com.littledogs.bluetoothcombo.bluetooth.BluetoothDeviceRepository
import com.littledogs.bluetoothcombo.bluetooth.PairedBluetoothDevice
import com.littledogs.bluetoothcombo.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {
    private lateinit var binding: ActivityMainBinding
    private lateinit var bluetoothDevices: BluetoothDeviceRepository
    private var pairedDevices = emptyList<PairedBluetoothDevice>()

    private val permissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) {
                refreshDevices()
            } else {
                showPermissionRequired()
            }
        }

    private val bluetoothStateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == BluetoothAdapter.ACTION_STATE_CHANGED) {
                refreshDevices()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        bluetoothDevices = BluetoothDeviceRepository(this)
        binding.openSettingsButton.setOnClickListener { openBluetoothSettings() }
        binding.refreshButton.setOnClickListener { checkPermissionAndRefresh() }

        checkPermissionAndRefresh()
    }

    override fun onStart() {
        super.onStart()
        ContextCompat.registerReceiver(
            this,
            bluetoothStateReceiver,
            IntentFilter(BluetoothAdapter.ACTION_STATE_CHANGED),
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
    }

    override fun onStop() {
        super.onStop()
        unregisterReceiver(bluetoothStateReceiver)
    }

    override fun onResume() {
        super.onResume()
        if (::bluetoothDevices.isInitialized && hasBluetoothConnectPermission()) {
            refreshDevices()
        }
    }

    private fun checkPermissionAndRefresh() {
        if (!bluetoothDevices.isBluetoothSupported) {
            binding.bluetoothStatus.text = getString(R.string.status_bluetooth_unsupported)
            showDevices(emptyList())
            return
        }

        val permission = bluetoothConnectPermission()
        if (permission == null ||
            ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED
        ) {
            refreshDevices()
        } else {
            permissionLauncher.launch(permission)
        }
    }

    private fun refreshDevices() {
        if (!hasBluetoothConnectPermission()) {
            showPermissionRequired()
            return
        }

        if (!bluetoothDevices.isBluetoothEnabled) {
            binding.bluetoothStatus.text = getString(R.string.status_bluetooth_off)
            showDevices(emptyList())
            return
        }

        pairedDevices = bluetoothDevices.getPairedDevices()
        binding.bluetoothStatus.text = if (pairedDevices.isEmpty()) {
            getString(R.string.status_no_paired_devices)
        } else {
            resources.getQuantityString(
                R.plurals.status_paired_devices,
                pairedDevices.size,
                pairedDevices.size,
            )
        }
        showDevices(pairedDevices)
    }

    private fun showDevices(devices: List<PairedBluetoothDevice>) {
        val names = devices.map(PairedBluetoothDevice::displayName)
            .ifEmpty { listOf(getString(R.string.no_devices_placeholder)) }
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, names).apply {
            setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        }

        binding.deviceOne.adapter = adapter
        binding.deviceTwo.adapter = adapter
        if (devices.size > 1) {
            binding.deviceTwo.setSelection(1)
        }

        val hasTwoDevices = devices.size >= 2
        binding.openSettingsButton.isEnabled = true
        binding.deviceOne.isEnabled = hasTwoDevices
        binding.deviceTwo.isEnabled = hasTwoDevices
    }

    private fun openBluetoothSettings() {
        if (!hasBluetoothConnectPermission()) {
            showPermissionRequired()
            return
        }

        if (pairedDevices.size < 2) {
            binding.bluetoothStatus.text = getString(R.string.status_pair_devices_first)
            startActivity(bluetoothDevices.bluetoothSettingsIntent())
            return
        }

        val firstIndex = binding.deviceOne.selectedItemPosition
        val secondIndex = binding.deviceTwo.selectedItemPosition
        if (firstIndex == secondIndex) {
            binding.bluetoothStatus.text = getString(R.string.status_select_different_devices)
            return
        }

        val selected = listOf(pairedDevices[firstIndex], pairedDevices[secondIndex])
        binding.bluetoothStatus.text = getString(
            R.string.status_open_settings,
            selected[0].name,
            selected[1].name,
        )
        startActivity(bluetoothDevices.bluetoothSettingsIntent())
    }

    private fun showPermissionRequired() {
        binding.bluetoothStatus.text = getString(R.string.status_permission)
        Snackbar.make(
            binding.root,
            R.string.permission_explanation,
            Snackbar.LENGTH_LONG,
        ).setAction(R.string.action_grant_permission) {
            bluetoothConnectPermission()?.let(permissionLauncher::launch)
                ?: refreshDevices()
        }.show()
    }

    private fun hasBluetoothConnectPermission(): Boolean {
        val permission = bluetoothConnectPermission() ?: return true
        return ContextCompat.checkSelfPermission(this, permission) ==
            PackageManager.PERMISSION_GRANTED
    }

    private fun bluetoothConnectPermission(): String? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Manifest.permission.BLUETOOTH_CONNECT
        } else {
            null
        }
}
