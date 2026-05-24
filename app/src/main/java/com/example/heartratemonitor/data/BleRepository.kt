package com.example.heartratemonitor.data

import android.annotation.SuppressLint
import android.bluetooth.*
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.util.UUID

// Standard BLE UUIDs for Heart Rate Profile
val HEART_RATE_SERVICE_UUID: UUID =
    UUID.fromString("0000180d-0000-1000-8000-00805f9b34fb")
val HEART_RATE_MEASUREMENT_UUID: UUID =
    UUID.fromString("00002a37-0000-1000-8000-00805f9b34fb")
val CLIENT_CHARACTERISTIC_CONFIG_UUID: UUID =
    UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")

data class BleDevice(val name: String, val address: String, val device: BluetoothDevice)

@SuppressLint("MissingPermission")
class BleRepository(private val context: Context) {

    private val bluetoothManager =
        context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
    private val bluetoothAdapter: BluetoothAdapter? = bluetoothManager.adapter
    private val bleScanner get() = bluetoothAdapter?.bluetoothLeScanner

    private var gatt: BluetoothGatt? = null

    // --- State Flows ---
    private val _scannedDevices = MutableStateFlow<List<BleDevice>>(emptyList())
    val scannedDevices: StateFlow<List<BleDevice>> = _scannedDevices

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning

    private val _connectionStatus = MutableStateFlow("Disconnected")
    val connectionStatus: StateFlow<String> = _connectionStatus

    private val _heartRate = MutableStateFlow<Int?>(null)
    val heartRate: StateFlow<Int?> = _heartRate

    // --- Scan Callback ---
    private val scanCallback = object : ScanCallback() {
        override fun onScanResult(callbackType: Int, result: ScanResult) {
            val device = result.device
            val name = device.name ?: "Unknown"
            val address = device.address
            val bleDevice = BleDevice(name, address, device)

            val current = _scannedDevices.value.toMutableList()
            if (current.none { it.address == address }) {
                current.add(bleDevice)
                _scannedDevices.value = current
            }
        }
    }

    // --- GATT Callback ---
    private val gattCallback = object : BluetoothGattCallback() {

        override fun onConnectionStateChange(gatt: BluetoothGatt, status: Int, newState: Int) {
            when (newState) {
                BluetoothProfile.STATE_CONNECTED -> {
                    _connectionStatus.value = "Connected"
                    gatt.discoverServices()
                }
                BluetoothProfile.STATE_DISCONNECTED -> {
                    _connectionStatus.value = "Disconnected"
                    _heartRate.value = null
                    gatt.close()
                }
            }
        }

        override fun onServicesDiscovered(gatt: BluetoothGatt, status: Int) {
            if (status == BluetoothGatt.GATT_SUCCESS) {
                val service = gatt.getService(HEART_RATE_SERVICE_UUID)
                val characteristic = service?.getCharacteristic(HEART_RATE_MEASUREMENT_UUID)

                if (characteristic != null) {
                    // Enable local notifications
                    gatt.setCharacteristicNotification(characteristic, true)

                    // Enable remote notifications via CCC descriptor
                    val descriptor = characteristic.getDescriptor(CLIENT_CHARACTERISTIC_CONFIG_UUID)
                    descriptor?.let {
                        it.value = BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
                        gatt.writeDescriptor(it)
                    }
                }
            }
        }

        override fun onCharacteristicChanged(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic
        ) {
            if (characteristic.uuid == HEART_RATE_MEASUREMENT_UUID) {
                val heartRateValue = parseHeartRate(characteristic.value)
                _heartRate.value = heartRateValue
            }
        }
    }

    // --- Parse Heart Rate Measurement (IEEE 11073) ---
    // Byte 0: flags. Bit 0 = 0 → HR in byte 1 (uint8); Bit 0 = 1 → HR in bytes 1-2 (uint16)
    private fun parseHeartRate(data: ByteArray): Int {
        if (data.isEmpty()) return 0
        val flag = data[0].toInt()
        return if (flag and 0x01 == 0) {
            data[1].toInt() and 0xFF          // uint8
        } else {
            (data[1].toInt() and 0xFF) or ((data[2].toInt() and 0xFF) shl 8)  // uint16
        }
    }

    // --- Public API ---

    fun startScan() {
        _scannedDevices.value = emptyList()
        _isScanning.value = true
        bleScanner?.startScan(scanCallback)
    }

    fun stopScan() {
        _isScanning.value = false
        bleScanner?.stopScan(scanCallback)
    }

    fun connectToDevice(device: BluetoothDevice) {
        stopScan()
        _connectionStatus.value = "Connecting"
        gatt = device.connectGatt(context, false, gattCallback)
    }

    fun disconnect() {
        gatt?.disconnect()
        gatt?.close()
        gatt = null
        _connectionStatus.value = "Disconnected"
        _heartRate.value = null
    }
}