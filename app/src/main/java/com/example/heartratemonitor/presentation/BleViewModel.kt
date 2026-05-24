package com.example.heartratemonitor.presentation

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.example.heartratemonitor.data.BleDevice
import com.example.heartratemonitor.data.BleRepository
import kotlinx.coroutines.flow.StateFlow

class BleViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = BleRepository(application.applicationContext)

    val scannedDevices: StateFlow<List<BleDevice>> = repository.scannedDevices
    val isScanning: StateFlow<Boolean> = repository.isScanning
    val connectionStatus: StateFlow<String> = repository.connectionStatus
    val heartRate: StateFlow<Int?> = repository.heartRate

    fun startScan() = repository.startScan()
    fun stopScan() = repository.stopScan()
    fun connectToDevice(device: BleDevice) = repository.connectToDevice(device.device)
    fun disconnect() = repository.disconnect()

    override fun onCleared() {
        super.onCleared()
        repository.disconnect()
        repository.stopScan()
    }
}